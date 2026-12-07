package dev.dsh.wxmod;

import android.util.Log;

import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.libxposed.api.XposedModule;

/**
 * Hook 安装器：配置 -> dex 定位 -> 挂载。
 * 默认 probe=true 只打候选，不真正拦截；把打出来的签名写进配置再关掉 probe。
 */
public final class HookInstaller {

    private static final String TAG = "WxMod";

    private HookInstaller() {}

    public static void install(XposedModule mod, HookConfig cfg, String apkPath, ClassLoader loader) {
        Map<String, Integer> hits = new HashMap<>();

        for (HookConfig.Rule rule : cfg.rules) {
            if (!rule.enabled) continue;

            List<Method> targets = new ArrayList<>();

            // 1) 配置里写死了签名，最稳
            if (rule.signature != null && !rule.signature.isEmpty()) {
                Method m = DexHunter.resolve(rule.signature, loader);
                if (m != null) targets.add(m);
            }

            // 2) 没有签名就用字符串反查
            if (targets.isEmpty() && !rule.strings.isEmpty()) {
                List<MethodData> cands = DexHunter.findMethodsUsingStrings(
                        apkPath, rule.strings, rule.classPrefix, 12);
                Log.i(TAG, "规则[" + rule.id + "] 候选 " + cands.size() + " 个 " + rule.note);
                for (MethodData d : cands) {
                    Log.i(TAG, "  候选 " + DexHunter.describe(d));
                    try {
                        Method m = d.getMethodInstance(loader);
                        if (m != null) targets.add(m);
                    } catch (Throwable t) {
                        Log.w(TAG, "  取方法失败: " + t);
                    }
                }
            }

            if (cfg.probe) {
                Log.i(TAG, "  探针模式，不挂载 " + rule.id);
                continue;
            }

            for (Method m : targets) {
                try {
                    mod.hook(m).intercept(chain -> {
                        String key = m.getDeclaringClass().getName() + "#" + m.getName();
                        int n = hits.merge(key, 1, Integer::sum);
                        if (n <= 5) {
                            // libxposed API 102：Chain.getArgs() 返回 List<Object>
                            List<Object> args = chain.getArgs();
                            Log.i(TAG, "hit[" + rule.id + "] " + key + " args=" + args);
                        }
                        if ("skip".equals(rule.mode)) {
                            return defaultValue(m.getReturnType());
                        }
                        Object ret = chain.proceed();
                        return "after".equals(rule.mode) ? defaultValue(m.getReturnType()) : ret;
                    });
                    Log.i(TAG, "已挂载 [" + rule.id + "] " + m);
                } catch (Throwable t) {
                    Log.e(TAG, "挂载失败 " + m + ": " + t);
                }
            }
        }
        Log.i(TAG, "安装结束，命中统计 " + hits);
    }

    private static Object defaultValue(Class<?> type) {
        if (type == void.class) return null;
        if (type == boolean.class) return false;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == char.class) return (char) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0f;
        if (type == double.class) return 0d;
        return null;
    }
}
