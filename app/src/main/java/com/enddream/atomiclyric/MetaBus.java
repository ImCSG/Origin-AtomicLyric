package com.enddream.atomiclyric;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.SystemClock;

/** Carries the real song meta from the music app process to the island process. */
public final class MetaBus {
    public static final String ACTION = "com.dsh.atomiclyric.META";
    public static final String ACTION_POS = "com.dsh.atomiclyric.POS";
    private static final String EXTRA_TITLE = "title";
    private static final String EXTRA_ARTIST = "artist";
    private static final String EXTRA_PKG = "pkg";
    private static final String EXTRA_STATE = "state";
    private static final String EXTRA_POS = "pos";
    private static final String EXTRA_PLAYING = "playing";
    private static final long TTL = 30L * 60L * 1000L;

    private static volatile String title = "";
    private static volatile String artist = "";
    private static volatile String pkg = "";
    private static volatile int state = -1;
    private static volatile long at;
    private static volatile boolean registered;

    private static volatile String posPkg = "";
    private static volatile long posMs = -1L;
    private static volatile long posAtElapsed;
    private static volatile boolean posPlaying;

    private MetaBus() {
    }

    public static void publish(Context ctx, String from, CharSequence t, CharSequence a, int st) {
        if (ctx == null) {
            return;
        }
        String ts = t == null ? "" : t.toString().trim();
        boolean stop = st == PlaybackState.STATE_STOPPED || st == PlaybackState.STATE_NONE;
        if (ts.isEmpty() && !stop) {
            return;
        }
        String as = a == null ? "" : a.toString().trim();
        Intent i = new Intent(ACTION);
        i.setPackage("com.vivo.systemuiplugin");
        i.putExtra(EXTRA_TITLE, ts);
        i.putExtra(EXTRA_ARTIST, as);
        i.putExtra(EXTRA_PKG, from == null ? "" : from);
        i.putExtra(EXTRA_STATE, st);
        try {
            ctx.sendBroadcast(i);
        } catch (Throwable ignored) {
        }
    }

    public static void publishPos(Context ctx, String from, long pos, boolean playing) {
        if (ctx == null) {
            return;
        }
        Intent i = new Intent(ACTION_POS);
        i.setPackage("com.vivo.systemuiplugin");
        i.putExtra(EXTRA_PKG, from == null ? "" : from);
        i.putExtra(EXTRA_POS, pos);
        i.putExtra(EXTRA_PLAYING, playing);
        try {
            ctx.sendBroadcast(i);
        } catch (Throwable ignored) {
        }
    }

    public static long position(String pkg) {
        String want = pkg == null ? "" : pkg;
        if (!want.isEmpty() && !posPkg.equals(want)) {
            return -1L;
        }
        long age = SystemClock.elapsedRealtime() - posAtElapsed;
        if (age < 0L || age > 2500L) {
            return -1L;
        }
        return posPlaying ? posMs + age : posMs;
    }

    public static synchronized void register(Context ctx) {
        if (registered || ctx == null) {
            return;
        }
        registered = true;
        try {
            IntentFilter f = new IntentFilter(ACTION);
            f.addAction(ACTION_POS);
            BroadcastReceiver r = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    if (i != null && ACTION_POS.equals(i.getAction())) {
                        acceptPos(i);
                    } else {
                        accept(i);
                    }
                }
            };
            if (Build.VERSION.SDK_INT >= 33) {
                ctx.registerReceiver(r, f, Context.RECEIVER_EXPORTED);
            } else {
                ctx.registerReceiver(r, f);
            }
            Dump.line("RX registered");
        } catch (Throwable t) {
            Dump.line("RX register fail " + t);
        }
    }

    private static synchronized void accept(Intent i) {
        try {
            String t = i.getStringExtra(EXTRA_TITLE);
            String a = i.getStringExtra(EXTRA_ARTIST);
            String p = i.getStringExtra(EXTRA_PKG);
            int st = i.getIntExtra(EXTRA_STATE, -1);
            if (t == null) {
                t = "";
            }
            if (p == null) {
                p = "";
            }
            if (t.startsWith("__")) {
                Dump.line("RX " + t);
                return;
            }
            boolean livePlaying = fresh() && state == PlaybackState.STATE_PLAYING;
            boolean stop = st == PlaybackState.STATE_STOPPED || st == PlaybackState.STATE_NONE;
            if (t.isEmpty() && !stop) {
                return;
            }
            boolean same = p.equals(pkg);
            boolean take = st == PlaybackState.STATE_PLAYING || !livePlaying || same;
            if (!take) {
                Dump.line("RX drop pkg=" + p + " st=" + st + " title=[" + t + "]");
                return;
            }
            if (stop && t.isEmpty()) {
                title = "";
                artist = "";
                at = 0L;
                state = st;
                Dump.line("RX clear pkg=" + p + " st=" + st);
                return;
            }
            title = t;
            artist = a == null ? "" : a;
            pkg = p;
            state = st;
            at = System.currentTimeMillis();
            Dump.line("RX title=[" + t + "] artist=[" + artist + "] pkg=" + p + " st=" + st);
        } catch (Throwable ignored) {
        }
    }

    private static void acceptPos(Intent i) {
        try {
            String p = i.getStringExtra(EXTRA_PKG);
            long pos = i.getLongExtra(EXTRA_POS, -1L);
            boolean playing = i.getBooleanExtra(EXTRA_PLAYING, false);
            if (pos < 0L) {
                return;
            }
            posPkg = p == null ? "" : p;
            posMs = pos;
            posPlaying = playing;
            posAtElapsed = SystemClock.elapsedRealtime();
        } catch (Throwable ignored) {
        }
    }

    public static long age() {
        return at == 0L ? Long.MAX_VALUE : System.currentTimeMillis() - at;
    }

    public static boolean fresh() {
        return at > 0 && System.currentTimeMillis() - at < TTL;
    }

    public static String title() {
        return fresh() ? title : "";
    }

    public static String artist() {
        return fresh() ? artist : "";
    }
}
