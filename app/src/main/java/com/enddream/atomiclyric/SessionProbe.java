package com.enddream.atomiclyric;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.service.notification.StatusBarNotification;

import java.util.List;

/**
 * Reads the real song title from the active MediaSession, falling back to the media notification.
 * Kugou publishes lyrics in the MediaSession metadata, which is what the island shows as title.
 */
public final class SessionProbe {
    private static volatile String cached;
    private static volatile String cachedArtist = "";
    private static volatile String cachedId = "";
    private static volatile long stamp;

    private SessionProbe() {
    }

    private static final java.util.concurrent.ExecutorService BG =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "dsh-probe");
                t.setDaemon(true);
                return t;
            });
    private static volatile boolean busy;

    public static String probe(Context context, String fallback) {
        String fb = fallback == null ? "" : fallback;
        if (context == null) {
            return fb;
        }
        long now = System.currentTimeMillis();
        if (now - stamp >= 2000L && !busy) {
            stamp = now;
            busy = true;
            final Context app = context.getApplicationContext() == null
                    ? context : context.getApplicationContext();
            final String miss = fb;
            BG.execute(() -> {
                try {
                    String t = fromSession(app);
                    if (t == null || t.isEmpty()) {
                        t = fromNotification(app);
                    }
                    if (t != null && !t.isEmpty()) {
                        cached = t;
                        Dump.line("SP ok [" + t + "]");
                    } else {
                        Dump.line("SP miss fb=[" + miss + "]");
                    }
                } catch (Throwable ignored) {
                } finally {
                    busy = false;
                }
            });
        }
        return cached == null ? fb : cached;
    }

    private static String fromSession(Context context) {
        try {
            Object svc = context.getSystemService("media_session");
            if (!(svc instanceof MediaSessionManager)) {
                Dump.line("SP no service");
                return null;
            }
            List<MediaController> list =
                    ((MediaSessionManager) svc).getActiveSessions((ComponentName) null);
            if (list == null) {
                Dump.line("SP no session");
                return null;
            }
            StringBuilder sb = new StringBuilder("SP sessions n=" + list.size());
            int seen = 0;
            for (MediaController mc : list) {
                if (seen++ < 6) {
                    sb.append(' ').append(mc.getPackageName());
                }
            }
            Dump.line(sb.toString());
            for (MediaController mc : list) {
                if (!Config.isMusicPackage(mc.getPackageName())) {
                    continue;
                }
                MediaMetadata md = mc.getMetadata();
                String id = md == null ? null
                        : md.getString(MediaMetadata.METADATA_KEY_MEDIA_ID);
                if (id != null && !id.isEmpty() && id.equals(cachedId)
                        && cached != null && !cached.isEmpty()) {
                    return cached;
                }
                String t = md == null ? null
                        : text(md.getText(MediaMetadata.METADATA_KEY_TITLE));
                String a = md == null ? null
                        : text(md.getText(MediaMetadata.METADATA_KEY_ARTIST));
                Dump.line("SP session " + mc.getPackageName() + " T=[" + t + "] A=[" + a + "]");
                String[] sa = songFromArtist(a);
                if (id != null && !id.isEmpty()) {
                    cachedId = id;
                }
                if (sa != null) {
                    cachedArtist = sa[0];
                    Dump.line("SP name from artist T=[" + sa[1] + "] A=[" + sa[0] + "]");
                    return sa[1];
                }
                if (t != null && !t.isEmpty()) {
                    if (a != null && !a.isEmpty()) {
                        cachedArtist = a;
                    }
                    return t;
                }
            }
        } catch (Throwable t) {
            Dump.line("SP session fail " + t);
        }
        return null;
    }

    private static String fromNotification(Context context) {
        try {
            Object svc = context.getSystemService("notification");
            if (!(svc instanceof NotificationManager)) {
                return null;
            }
            StatusBarNotification[] all =
                    ((NotificationManager) svc).getActiveNotifications();
            if (all == null) {
                Dump.line("SP no notif");
                return null;
            }
            StringBuilder head = new StringBuilder("SP notifs n=" + all.length);
            for (StatusBarNotification sbn : all) {
                Notification n0 = sbn.getNotification();
                if (n0 != null && n0.extras != null
                        && n0.extras.getCharSequence(Notification.EXTRA_TITLE) != null) {
                    head.append(' ').append(sbn.getPackageName());
                }
            }
            Dump.line(head.toString());
            int logged = 0;
            for (StatusBarNotification sbn : all) {
                String pkg = sbn.getPackageName();
                Notification n = sbn.getNotification();
                if (n == null || n.extras == null) {
                    continue;
                }
                String t = text(n.extras.getCharSequence(Notification.EXTRA_TITLE));
                String x = text(n.extras.getCharSequence(Notification.EXTRA_TEXT));
                String s = text(n.extras.getCharSequence(Notification.EXTRA_SUB_TEXT));
                boolean music = Config.isMusicPackage(pkg);
                if ((music || !t.isEmpty()) && logged < 8) {
                    logged++;
                    Dump.line("SP n " + pkg + (music ? "*" : "") + " T=[" + t + "] X=[" + x
                            + "] S=[" + s + "]");
                }
                if (!music || t.isEmpty()) {
                    continue;
                }
                return t;
            }
        } catch (Throwable t) {
            Dump.line("SP notif fail " + t);
        }
        return null;
    }

    /** Kugou lyric mode packs "artists-song (album)" into the artist field. */
    static String[] songFromArtist(String a) {
        if (a == null) {
            return null;
        }
        String s = a.trim();
        int par = s.lastIndexOf(" (");
        int dash = par > 0 ? s.lastIndexOf('-', par) : s.lastIndexOf('-');
        if (dash <= 0) {
            return null;
        }
        String artist = s.substring(0, dash).trim();
        String song = (par > 0 ? s.substring(dash + 1, par) : s.substring(dash + 1)).trim();
        if (artist.isEmpty() || song.isEmpty()) {
            return null;
        }
        return new String[]{artist, song};
    }

    public static String artist() {
        return cachedArtist == null ? "" : cachedArtist;
    }

    private static String text(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
