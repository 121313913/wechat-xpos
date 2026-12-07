package dev.dsh.wxmod;

import android.util.Log;

import java.util.List;
import java.util.Map;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

/**
 * 微信模块入口类。类名必须与 META-INF/xposed/java_init.list 中的一行一致。
 * 框架签名：libxposed API 102（LSPosed 2.x / Vector 均支持）。
 */
public class WxModule extends XposedModule {

    public static final String TAG = "WxMod";
    private static final String TARGET_PKG = "com.tencent.mm";

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        Log.i(TAG, "module loaded");
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        if (!TARGET_PKG.equals(param.getPackageName())) {
            return;
        }
        ClassLoader loader = param.getClassLoader();
        String apkPath = param.getApplicationInfo().sourceDir;
        Log.i(TAG, "微信已加载: " + apkPath + " / loader=" + loader.getClass().getName());

        HookConfig cfg = HookConfig.load();
        Log.i(TAG, "配置: probe=" + cfg.probe + ", rules=" + cfg.rules.size());

        try {
            HookInstaller.install(this, cfg, apkPath, loader);
        } catch (Throwable t) {
            Log.e(TAG, "安装 Hook 失败", t);
        }
    }

    /** 供 HookInstaller 复用的统计输出 */
    static void dump(List<Map.Entry<String, String>> rows) {
        for (Map.Entry<String, String> e : rows) {
            Log.i(TAG, "candidate " + e.getKey() + " -> " + e.getValue());
        }
    }
}
