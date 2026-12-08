package com.enddream.atomiclyric;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

public class ModuleEntry extends XposedModule {
    private static volatile String PROCESS = "";

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        PROCESS = param.getProcessName();
        Logx.initModule(this);
        try {
            Config.setRemote(getRemotePreferences("atomiclyric"));
        } catch (Throwable t) {
            Logx.w("remote preferences unavailable " + t);
        }
        Logx.i("module loaded process=" + param.getProcessName()
                + " api=" + getApiVersion()
                + " framework=" + getFrameworkName() + " " + getFrameworkVersion());
        Logx.flush();
    }

    @Override
    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        Logx.initModule(this);
        install(param.getPackageName(), param.getDefaultClassLoader());
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        Logx.initModule(this);
        install(param.getPackageName(), param.getClassLoader());
    }

    private static String processName() {
        String p = PROCESS;
        if (p == null || p.isEmpty()) {
            try {
                Object v = Class.forName("android.app.ActivityThread")
                        .getMethod("currentProcessName")
                        .invoke(null);
                p = v instanceof String ? (String) v : "";
            } catch (Throwable ignored) {
                p = "";
            }
        }
        return p == null ? "" : p;
    }

    private void install(String pkg, ClassLoader cl) {
        try {
            Dump.line("VER CSGv1 pkg=" + pkg + " pid=" + android.os.Process.myPid());
            if ("com.vivo.systemuiplugin".equals(pkg)) {
                Logx.setChannel("i");
                Logx.i("island process " + processName());
                IslandProcessHooks.install(this, cl);
            } else if ("com.vivo.musicwidgetmix".equals(pkg)) {
                Logx.setChannel("w");
                WidgetLrc.install(this, cl);
            } else if ("com.kugou.android".equals(pkg)
                    || "com.kugou.android.lite".equals(pkg)
                    || "com.netease.cloudmusic".equals(pkg)) {
                Logx.setChannel("k");
                Logx.i("music process " + pkg + " " + processName());
                KgHooks.install(this, cl, pkg);
            }
        } catch (Throwable t) {
            Logx.e("install failed " + pkg, t);
        }
        Logx.flush();
    }
}
