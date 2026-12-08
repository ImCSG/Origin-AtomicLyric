package com.enddream.atomiclyric;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** Best-effort diagnostics written to world-readable storage so the host can read them. */
public final class Dump {
    private static final String[] PATHS = {
            "/sdcard/Android/media/com.dsh.atomiclyric/diag.log",
            "/sdcard/Download/DSH-Go/atomiclyric/diag.log"
    };
    private static final long MAX = 512L * 1024L;
    private static final long[] FAILED_UNTIL = new long[PATHS.length];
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

    private Dump() {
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

    private static void write(String msg) {
        long now = System.currentTimeMillis();
        String row = now + " " + msg + "\n";
        byte[] bytes = row.getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < PATHS.length; i++) {
            if (now < FAILED_UNTIL[i]) {
                continue;
            }
            try {
                File f = new File(PATHS[i]);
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
                Logx.d("dump fail " + t);
            }
        }
    }
}
