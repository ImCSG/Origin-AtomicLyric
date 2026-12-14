package com.enddream.atomiclyric;

import android.content.ContentResolver;
import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import io.github.libxposed.api.XposedModule;

public final class Logx {
    public static final int D = 1;
    public static final int I = 2;
    public static final int W = 3;
    public static final int E = 4;
    public static final int C = 5;

    private static final String TAG = "AtomicLyric";
    private static final long MAX = 512 * 1024L;
    private static final String PKG = "com.enddream.atomiclyric";

    private static volatile XposedModule module;
    private static volatile boolean appMode;
    private static volatile File appFile;
    private static volatile String channel = "i";
    private static volatile int thCache = 2;
    private static volatile long thAt;
    private static volatile long seq;
    private static volatile long lastFlush;
    private static final List<String> PENDING = new ArrayList<>();

    private Logx() {
    }

    public static void initModule(XposedModule m) {
        module = m;
    }

    public static void setChannel(String c) {
        channel = c;
    }

    public static void initApp(Context ctx) {
        appMode = true;
        appFile = new File(dir(ctx), "app.log");
        thAt = 0;
    }

    static File dir(Context ctx) {
        File d = null;
        try {
            d = ctx.getExternalFilesDir(null);
        } catch (Throwable ignored) {
        }
        if (d == null) {
            d = ctx.getFilesDir();
        }
        return d;
    }

    public static File appFile() {
        return appFile;
    }

    public static File moduleFile(Context ctx) {
        return new File(dir(ctx), "module.log");
    }

    public static int threshold() {
        long now = System.currentTimeMillis();
        if (now - thAt > 2000L) {
            thAt = now;
            int v = Config.logLevel();
            thCache = v <= 0 ? 1 : v;
        }
        return thCache;
    }

    public static void d(String msg) {
        write(D, msg);
    }

    public static void i(String msg) {
        write(I, msg);
    }

    public static void w(String msg) {
        write(W, msg);
    }

    public static void e(String msg, Throwable t) {
        write(E, msg + (t == null ? "" : " :: " + Log.getStackTraceString(t)));
    }

    /** 诊断行：绕过日志等级过滤，保证关键信息一定能进导出文件。 */
    public static void diag(String msg) {
        write(I, msg, true);
    }

    private static void write(int level, String msg) {
        write(level, msg, false);
    }

    private static void write(int level, String msg, boolean force) {
        if (!force && level < threshold()) {
            return;
        }
        String line = System.currentTimeMillis() + "|" + levelChar(level) + "|" + msg + "\n";
        Log.println(level >= E ? Log.ERROR : level == W ? Log.WARN : Log.INFO, TAG, msg);
        XposedModule m = module;
        if (m != null) {
            try {
                m.log(Log.INFO, TAG, msg);
            } catch (Throwable ignored) {
            }
        }
        if (appMode) {
            append(appFile, line);
            return;
        }
        synchronized (PENDING) {
            PENDING.add(line);
            if (PENDING.size() > 800) {
                PENDING.remove(0);
            }
        }
        long now = System.currentTimeMillis();
        if (now - lastFlush > 1000L) {
            lastFlush = now;
            flush();
        }
    }

    public static void flush() {
        if (appMode) {
            return;
        }
        String chunk;
        long s;
        synchronized (PENDING) {
            if (PENDING.isEmpty()) {
                return;
            }
            StringBuilder sb = new StringBuilder();
            for (String l : PENDING) {
                sb.append(l.replace('\n', ' ').replace('\u0001', ' ')).append('\n');
            }
            chunk = sb.toString();
            PENDING.clear();
            long now = System.currentTimeMillis();
            s = Math.max(seq + 1L, now);
            seq = s;
        }
        try {
            ContentResolver cr = Config.resolver();
            if (cr == null) {
                return;
            }
            Settings.Global.putLong(cr, "atomiclyric_log_seq_" + channel, s);
            Settings.Global.putString(cr, "atomiclyric_log_buf_" + channel, chunk);
            // 环形保留最近约 6KB，导出时即使应用没在持续拉取也能拿到这段时间的诊断。
            try {
                String ring = Settings.Global.getString(cr, "atomiclyric_log_ring_" + channel);
                String merged = (ring == null ? "" : ring) + chunk;
                if (merged.length() > 6000) {
                    merged = merged.substring(merged.length() - 6000);
                    int nl = merged.indexOf('\n');
                    if (nl > 0) {
                        merged = merged.substring(nl + 1);
                    }
                }
                Settings.Global.putString(cr, "atomiclyric_log_ring_" + channel, merged);
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }

    private static void append(File f, String line) {
        if (f == null) {
            return;
        }
        try {
            File d = f.getParentFile();
            if (d != null && !d.exists()) {
                d.mkdirs();
            }
            if (f.length() > MAX) {
                File old = new File(f.getPath() + ".1");
                if (old.exists()) {
                    old.delete();
                }
                f.renameTo(old);
            }
            try (FileOutputStream out = new FileOutputStream(f, true)) {
                out.write(line.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {
        }
    }

    public static String levelChar(int l) {
        switch (l) {
            case D:
                return "D";
            case W:
                return "W";
            case E:
                return "E";
            case C:
                return "C";
            default:
                return "I";
        }
    }
}
