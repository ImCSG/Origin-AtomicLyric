package com.enddream.atomiclyric;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Best-effort diagnostics written to world-readable storage so the host can read them. */
public final class Dump {
    /** 回退路径：旧版写死的位置，老设备/本机仍可写。 */
    private static final String[] FALLBACK = {
            "/sdcard/Android/media/com.dsh.atomiclyric/diag.log",
            "/sdcard/Download/DSH-Go/atomiclyric/diag.log"
    };
    private static final long MAX = 512L * 1024L;
    private static volatile List<File> targets;
    private static final java.util.concurrent.ThreadPoolExecutor QUEUE =
            new java.util.concurrent.ThreadPoolExecutor(1, 1, 0L,
                    java.util.concurrent.TimeUnit.MILLISECONDS,
                    new java.util.concurrent.ArrayBlockingQueue<>(256),
                    r -> {
                        Thread t = new Thread(r, "dsh-dump");
                        t.setDaemon(true);
                        return t;
                    },
                    new java.util.concurrent.ThreadPoolExecutor.DiscardPolicy());
    private static long lastTry;
    private static String lastMsg = "";
    private static long lastSame;
    private static final long[] FAILED_UNTIL = new long[8];

    private Dump() {
    }

    /**
     * 绑定时调用一次。优先写宿主进程可访问的目录：
     * 1) 本应用专属的外部媒体目录 /sdcard/Android/media/&lt;pkg&gt;/
     * 2) 外部私有目录 /sdcard/Android/data/&lt;pkg&gt;/files/
     * 其余线程/宿主进程都能读（Android 11+ 对 Android/data 有限制，所以 media 目录排第一）。
     */
    public static synchronized void init(Context ctx) {
        if (targets != null || ctx == null) {
            return;
        }
        List<File> list = new ArrayList<>();
        try {
            File[] media = ctx.getExternalMediaDirs();
            if (media != null && media.length > 0 && media[0] != null) {
                list.add(new File(media[0], "diag.log"));
            }
        } catch (Throwable ignored) {
        }
        try {
            File ext = ctx.getExternalFilesDir(null);
            if (ext != null) {
                list.add(new File(ext, "diag.log"));
            }
        } catch (Throwable ignored) {
        }
        for (String p : FALLBACK) {
            list.add(new File(p));
        }
        targets = list;
    }

    /** 当前实际写入的诊断文件（可能多个），供导出日志时读取。 */
    public static List<File> files() {
        List<File> out = new ArrayList<>();
        List<File> t = targets;
        if (t != null) {
            out.addAll(t);
        } else {
            for (String p : FALLBACK) {
                out.add(new File(p));
            }
        }
        return out;
    }

    public static void lineForce(String msg) {
        QUEUE.execute(() -> write(msg));
    }

    public static void line(String msg) {
        long now = System.currentTimeMillis();
        if (now - lastTry < 250L) {
            return;
        }
        lastTry = now;
        if (msg.equals(lastMsg) && now - lastSame < 10000L) {
            return;
        }
        lastMsg = msg;
        lastSame = now;
        QUEUE.execute(() -> write(msg));
    }

    /** 需要镜像进「模块日志」的关键诊断前缀：导出日志时不依赖文件权限也能看到。 */
    private static final String[] MIRROR = {
            "VER ", "LAYOUT ", "REJ ", "inject ", "inject skip", "native bind",
            "island ", "KARAOKE ", "GEOM", "switch ctl", "tpl hook", "tf ",
            "font base", "dump fail", "track change", "probe wins", "stale title",
    };

    private static boolean mirrorable(String msg) {
        for (String k : MIRROR) {
            if (msg.startsWith(k)) {
                return true;
            }
        }
        return false;
    }

    private static void write(String msg) {
        if (mirrorable(msg)) {
            Logx.diag("[diag] " + msg);
        }
        long now = System.currentTimeMillis();
        String row = now + " " + msg + "\n";
        byte[] bytes = row.getBytes(StandardCharsets.UTF_8);
        List<File> list = files();
        for (int i = 0; i < list.size() && i < FAILED_UNTIL.length; i++) {
            if (now < FAILED_UNTIL[i]) {
                continue;
            }
            try {
                File f = list.get(i);
                File d = f.getParentFile();
                if (d != null && !d.exists()) {
                    d.mkdirs();
                }
                if (f.length() > MAX) {
                    f.delete();
                }
                try (FileOutputStream out = new FileOutputStream(f, true)) {
                    out.write(bytes);
                }
            } catch (Throwable t) {
                FAILED_UNTIL[i] = now + 60000L;
                Logx.d("dump fail " + f2name(list, i) + " " + t);
            }
        }
    }

    private static String f2name(List<File> list, int i) {
        try {
            return list.get(i).getAbsolutePath();
        } catch (Throwable t) {
            return "?";
        }
    }
}
