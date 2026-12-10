package com.enddream.atomiclyric;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public final class RestartHelper {
    public static final String SYSTEM_UI = "com.android.systemui";

    private RestartHelper() {
    }

    public static boolean root() {
        return exec("id") .contains("uid=0");
    }

    public static final String ISLAND = "com.android.systemui:island";

    public static final String[] MUSIC = {
            "com.netease.cloudmusic",
            "com.tencent.qqmusic",
            "com.kugou.android",
            "com.kugou.android.lite",
            "com.android.mediacenter",
            "com.bbk.iqoo.music",
            "cn.kuwo.player",
            "com.kuwo.kwmusic",
    };

    public static String restartIsland() {
        StringBuilder sb = new StringBuilder();
        // pkill -f 的模式本身会出现在 su 命令行里，用 [c] 让匹配串不命中自己。
        sb.append(exec("pkill -9 -f '[c]om.vivo.systemuiplugin' || true"));
        sb.append(exec("pkill -9 -f '[c]om.android.systemui:island' || true"));
        sb.append(exec("pkill -9 -f '[c]om.vivo.systemuiplugin:island' || true"));
        return sb.toString().trim();
    }

    public static String restartPackage(String pkg) {
        String out = exec("am force-stop " + pkg).trim();
        if (out.isEmpty()) {
            out = exec("pkill -9 -f '[c]" + pkg.substring(1) + "' || true").trim();
        }
        return out;
    }

    public static List<String> installedMusicApps(Context ctx) {
        List<String> out = new ArrayList<>();
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : MUSIC) {
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                if (ai != null) {
                    out.add(pkg + "|" + pm.getApplicationLabel(ai));
                }
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    public static String exec(String cmd) {
        StringBuilder sb = new StringBuilder();
        Process p = null;
        try {
            ProcessBuilder pb = new ProcessBuilder("su", "-c", cmd);
            pb.redirectErrorStream(true);
            p = pb.start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line).append('\n');
            }
            p.waitFor();
        } catch (Throwable t) {
            sb.append("err:").append(t);
        } finally {
            if (p != null) {
                p.destroy();
            }
        }
        return sb.toString();
    }
}
