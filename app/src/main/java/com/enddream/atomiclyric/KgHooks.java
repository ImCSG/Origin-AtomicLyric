package com.enddream.atomiclyric;

import android.app.Notification;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.Parcelable;

import java.lang.reflect.Method;

import io.github.libxposed.api.XposedModule;

/** Runs inside a music app and forwards the real song meta to the island. */
public final class KgHooks {
    private static boolean hooked;
    private static volatile boolean helloDone;
    private static volatile String PKG = "";
    private static volatile String lastTitle = "";
    private static volatile String lastArtist = "";
    private static volatile int state = -1;
    private static volatile String lastId = "";
    private static volatile boolean focused;
    private static volatile boolean playing;

    private KgHooks() {
    }

    static synchronized void install(XposedModule m, ClassLoader cl, String pkg) {
        if (hooked) {
            return;
        }
        hooked = true;
        PKG = pkg == null ? "" : pkg;
        hookMedia(m, cl);
        hookState(m, cl);
        hookNotify(m, cl);
        hookFocus(m, cl);
        hookPosition(m, cl);
        hello();
    }

    private static void hookMedia(XposedModule m, ClassLoader cl) {
        try {
            Class<?> ms = Class.forName("android.media.session.MediaSession", false, cl);
            Method setMeta = ms.getDeclaredMethod("setMetadata", MediaMetadata.class);
            m.hook(setMeta).intercept(chain -> {
                try {
                    Object arg = chain.getArg(0);
                    if (arg instanceof MediaMetadata) {
                        MediaMetadata md = (MediaMetadata) arg;
                        CharSequence t = md.getText(MediaMetadata.METADATA_KEY_TITLE);
                        CharSequence a = md.getText(MediaMetadata.METADATA_KEY_ARTIST);
                        String id = md.getString(MediaMetadata.METADATA_KEY_MEDIA_ID);
                        long dur = md.getLong(MediaMetadata.METADATA_KEY_DURATION);
                        String album = md.getString(MediaMetadata.METADATA_KEY_ALBUM);
                        Dump.line("PUB meta id=" + id + " dur=" + dur + " state=" + state
                                + " title=[" + (t == null ? "" : t) + "] artist=["
                                + (a == null ? "" : a) + "] album=[" + album + "]");
                        if (t != null && t.length() > 0) {
                            String nt = t.toString().trim();
                            String na = a == null ? "" : a.toString().trim();
                            boolean newTrack = id != null && !id.isEmpty() && !id.equals(lastId);
                            boolean sameId = id != null && !id.isEmpty() && id.equals(lastId);
                            boolean adopt;
                            if (newTrack) {
                                lastId = id;
                                adopt = true;
                            } else if (!sameId) {
                                adopt = lastTitle.isEmpty() || looksLyric(lastTitle);
                            } else {
                                adopt = lastTitle.isEmpty()
                                        || (looksLyric(lastTitle) && !looksLyric(nt));
                            }
                            // Kugou lyric mode writes "artists-title (album)" into the artist
                            // field and a lyric line into the title; prefer the encoded song name.
                            String[] sa = splitArtist(na);
                            if (sa != null && !nt.equals(sa[1])) {
                                nt = sa[1];
                                na = sa[0];
                                Dump.line("PUB name from artist title=[" + nt + "] artist=[" + na + "]");
                            }
                            if (adopt) {
                                lastTitle = nt;
                                lastArtist = na;
                                Dump.line("PUB adopt title=[" + nt + "] artist=[" + na + "]");
                                if (state == PlaybackState.STATE_PLAYING && focused) {
                                    publish();
                                }
                            } else {
                                Dump.line("PUB keep [" + lastTitle + "] over [" + nt + "]");
                            }
                        }
                    }
                } catch (Throwable t) {
                    Logx.e("kg publish", t);
                }
                return chain.proceed();
            });
            Logx.i("kg media hook ok");
        } catch (Throwable t) {
            Logx.e("kg media hook", t);
        }
    }

    private static void hookState(XposedModule m, ClassLoader cl) {
        try {
            Class<?> ms = Class.forName("android.media.session.MediaSession", false, cl);
            Method setState = ms.getDeclaredMethod("setPlaybackState", PlaybackState.class);
            m.hook(setState).intercept(chain -> {
                try {
                    Object arg = chain.getArg(0);
                    if (arg instanceof PlaybackState) {
                        int s = ((PlaybackState) arg).getState();
                        if (s != state) {
                            state = s;
                            Dump.line("PUB state=" + s + " title=[" + lastTitle + "]");
                            if (s == PlaybackState.STATE_STOPPED
                                    || s == PlaybackState.STATE_NONE) {
                                lastId = "";
                                lastTitle = "";
                                lastArtist = "";
                            }
                        }
                        if (s == PlaybackState.STATE_PLAYING && focused && !lastTitle.isEmpty()) {
                            publish();
                        }
                    }
                } catch (Throwable t) {
                    Logx.e("kg state", t);
                }
                return chain.proceed();
            });
            Logx.i("kg state hook ok");
        } catch (Throwable t) {
            Logx.e("kg state hook", t);
        }
    }

    /** "artists-title (album)" -> {artists, title}, or null when not that shape. */
    private static String[] splitArtist(String a) {
        if (a == null) {
            return null;
        }
        int dash = a.lastIndexOf('-');
        if (dash <= 0 || dash >= a.length() - 1) {
            return null;
        }
        String left = a.substring(0, dash).trim();
        String right = a.substring(dash + 1).trim();
        int par = right.lastIndexOf(" (");
        if (par > 0) {
            right = right.substring(0, par).trim();
        }
        if (left.isEmpty() || right.isEmpty()) {
            return null;
        }
        return new String[]{left, right};
    }

    private static boolean looksLyric(String s) {
        if (s == null) {
            return false;
        }
        String[] p = {"词：", "曲：", "编曲", "和声", "混音", "制作人", "作词", "作曲", "录音",
                "母带", "吉他", "贝斯", "鼓：", "弦乐", "出品", "监制", "统筹", "企划", "SP：",
                "OP：", "词:", "曲:"};
        for (String x : p) {
            if (s.startsWith(x)) {
                return true;
            }
        }
        return false;
    }

    private static void publish() {
        MetaBus.publish(app(), PKG, lastTitle, lastArtist, state);
    }

    private static void hookNotify(XposedModule m, ClassLoader cl) {
        try {
            Class<?> nm = Class.forName("android.app.NotificationManager", false, cl);
            int count = 0;
            for (Method mm : nm.getDeclaredMethods()) {
                if (!"notify".equals(mm.getName())) {
                    continue;
                }
                boolean has = false;
                for (Class<?> p : mm.getParameterTypes()) {
                    if (p == Notification.class) {
                        has = true;
                    }
                }
                if (!has) {
                    continue;
                }
                m.hook(mm).intercept(chain -> {
                    try {
                        for (int i = 0; i < 5; i++) {
                            Object a;
                            try {
                                a = chain.getArg(i);
                            } catch (Throwable t) {
                                break;
                            }
                            if (a instanceof Notification) {
                                onNotification((Notification) a);
                                break;
                            }
                        }
                    } catch (Throwable t) {
                        Logx.e("kg notify", t);
                    }
                    return chain.proceed();
                });
                count++;
            }
            Logx.i("kg notify hooks " + count);
        } catch (Throwable t) {
            Logx.e("kg notify hook", t);
        }
    }

    private static void onNotification(Notification n) {
        Bundle e = n.extras;
        if (e == null) {
            return;
        }
        Parcelable ms = e.getParcelable(Notification.EXTRA_MEDIA_SESSION);
        boolean media = ms != null || Notification.CATEGORY_TRANSPORT.equals(n.category);
        if (!media) {
            return;
        }
        CharSequence t = e.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence x = e.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence s = e.getCharSequence(Notification.EXTRA_SUB_TEXT);
        if (t == null || t.length() == 0) {
            return;
        }
        // Kugou puts the current lyric line into the notification title, so it is NOT a
        // reliable song title. MediaSession metadata is authoritative; only log here.
        Dump.line("NTF state=" + state + " title=[" + t + "] text=[" + x + "] sub=[" + s + "]");
    }

    private static void hookFocus(XposedModule m, ClassLoader cl) {
        try {
            Class<?> am = Class.forName("android.media.AudioManager", false, cl);
            int count = 0;
            for (Method mm : am.getDeclaredMethods()) {
                String n = mm.getName();
                if (!"requestAudioFocus".equals(n) && !"abandonAudioFocus".equals(n)
                        && !"abandonAudioFocusRequest".equals(n)) {
                    continue;
                }
                final boolean abandon = !"requestAudioFocus".equals(n);
                m.hook(mm).intercept(chain -> {
                    Object r = chain.proceed();
                    try {
                        if (abandon) {
                            focused = false;
                            Dump.line("PUB focus abandoned");
                        } else {
                            int code = r instanceof Integer ? (Integer) r : -1;
                            focused = code == 1;
                            Dump.line("PUB focus=" + code + " state=" + state);
                            if (focused && state == PlaybackState.STATE_PLAYING
                                    && !lastTitle.isEmpty()) {
                                publish();
                            }
                        }
                    } catch (Throwable t) {
                        Logx.e("kg focus", t);
                    }
                    return r;
                });
                count++;
            }
            Logx.i("kg focus hooks " + count);
        } catch (Throwable t) {
            Logx.e("kg focus hook", t);
        }
    }

    private static void hello() {
        if (helloDone) {
            return;
        }
        helloDone = true;
        Thread th = new Thread(() -> {
            for (int i = 0; i < 30; i++) {
                Context c = app();
                if (c != null) {
                    MetaBus.publish(c, PKG, "__KG_HELLO__ pid=" + android.os.Process.myPid(), "",
                            state);
                    Logx.i("kg hello sent");
                    Dump.line("HELLO pid=" + android.os.Process.myPid());
                    return;
                }
                try {
                    Thread.sleep(1000L);
                } catch (InterruptedException ignored) {
                }
            }
        }, "kg-hello");
        th.setDaemon(true);
        th.start();
    }

    private static volatile long lastPosAt;
    private static volatile long lastPosValue = -1L;
    private static volatile long lastPosAtMove;
    private static volatile long lastPosLog;

    private static final java.util.ArrayList<Object> PLAYERS = new java.util.ArrayList<>();
    private static volatile boolean pollerStarted;

    private static void hookPosition(XposedModule m, ClassLoader cl) {
        try {
            Class<?> mp = Class.forName("android.media.MediaPlayer", false, cl);
            Method st = mp.getDeclaredMethod("start");
            m.hook(st).intercept(chain -> {
                Object r = chain.proceed();
                track(chain.getThisObject());
                return r;
            });
            for (java.lang.reflect.Constructor<?> ctor : mp.getDeclaredConstructors()) {
                m.hook(ctor).intercept(chain -> {
                    Object r = chain.proceed();
                    track(chain.getThisObject());
                    return r;
                });
            }
            Dump.lineForce("POS hook ok MediaPlayer");
        } catch (Throwable t) {
            Dump.lineForce("POS hook fail " + t);
        }
        hookGetPos(m, cl, "androidx.media3.exoplayer.ExoPlayerImpl");
        hookGetPos(m, cl, "com.google.android.exoplayer2.ExoPlayerImpl");
        startPosPoller();
    }

    private static void track(Object o) {
        if (o == null) {
            return;
        }
        synchronized (PLAYERS) {
            if (PLAYERS.contains(o)) {
                return;
            }
            PLAYERS.add(o);
            while (PLAYERS.size() > 4) {
                PLAYERS.remove(0);
            }
        }
        Dump.lineForce("POS track " + o.getClass().getName());
    }

    private static void startPosPoller() {
        if (pollerStarted) {
            return;
        }
        pollerStarted = true;
        Thread th = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(200L);
                } catch (InterruptedException ignored) {
                    return;
                }
                pollOnce();
            }
        }, "kg-pos");
        th.setDaemon(true);
        th.start();
    }

    private static void pollOnce() {
        synchronized (PLAYERS) {
            for (int i = PLAYERS.size() - 1; i >= 0; i--) {
                Object o = PLAYERS.get(i);
                try {
                    Method gp = o.getClass().getMethod("getCurrentPosition");
                    Object pos = gp.invoke(o);
                    if (!(pos instanceof Number)) {
                        continue;
                    }
                    Method ip = o.getClass().getMethod("isPlaying");
                    boolean pl = Boolean.TRUE.equals(ip.invoke(o));
                    publishPos(((Number) pos).longValue(), pl);
                } catch (Throwable t) {
                    PLAYERS.remove(i);
                }
            }
        }
    }

    private static void hookGetPos(XposedModule m, ClassLoader cl, String cls) {
        try {
            Class<?> c = Class.forName(cls, false, cl);
            Method gcp = c.getDeclaredMethod("getCurrentPosition");
            m.hook(gcp).intercept(chain -> {
                Object r = chain.proceed();
                try {
                    if (r instanceof Number) {
                        publishPos(((Number) r).longValue(), playing);
                    }
                } catch (Throwable ignored) {
                }
                return r;
            });
            Dump.lineForce("POS hook ok " + cls);
        } catch (Throwable t) {
            Dump.lineForce("POS hook absent " + cls);
        }
    }

    private static void publishPos(long pos, boolean pl) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastPosAt < 200L) {
            return;
        }
        lastPosAt = now;
        playing = pl;
        if (pos < 0L) {
            return;
        }
        if (now - lastPosLog > 5000L) {
            lastPosLog = now;
            Dump.lineForce("POS " + PKG + " pos=" + pos + " playing=" + pl);
        }
        MetaBus.publishPos(app(), PKG, pos, pl);
    }

    private static Context app() {
        try {
            Object o = Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication").invoke(null);
            if (o instanceof Context) {
                return (Context) o;
            }
        } catch (Throwable ignored) {
        }
        try {
            Object at = Class.forName("android.app.ActivityThread")
                    .getMethod("currentActivityThread").invoke(null);
            if (at != null) {
                Object o = at.getClass().getMethod("getSystemContext").invoke(at);
                if (o instanceof Context) {
                    return (Context) o;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
