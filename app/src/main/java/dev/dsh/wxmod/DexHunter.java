package dev.dsh.wxmod;

import android.util.Log;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 用 DexKit 在微信 dex 里按"字符串常量"反查方法 —— 这就是抖牛那类模块里
 * libdexkit.so 干的事：微信每个版本都会混淆类名，但界面文案（"撤回了一条消息"）
 * 不会变，所以字符串是最稳的锚点。
 *
 * 依赖 org.luckypray:dexkit:2.0.4，接口已按源码核对：
 *   FindMethod.create().matcher(MethodMatcher.create().usingStrings(String...))
 *   DexKitBridge.create(String) / findMethod(FindMethod) -> List&lt;MethodData&gt;
 *   MethodData.getMethodInstance(ClassLoader) / getMethodSign() / getClassName()
 */
public final class DexHunter {

    private static final String TAG = "WxMod";

    private DexHunter() {}

    public static List<MethodData> findMethodsUsingStrings(String apkPath,
                                                          List<String> strings,
                                                          String classPrefix,
                                                          int limit) {
        if (strings == null || strings.isEmpty()) return Collections.emptyList();
        List<MethodData> out = new ArrayList<>();
        try (DexKitBridge bridge = DexKitBridge.create(apkPath)) {
            MethodMatcher matcher = MethodMatcher.create()
                    .usingStrings(strings.toArray(new String[0]));
            List<MethodData> all = bridge.findMethod(FindMethod.create().matcher(matcher));
            for (MethodData d : all) {
                if (classPrefix != null && !classPrefix.isEmpty()) {
                    String cls = d.getClassName();
                    if (cls == null || !cls.startsWith(classPrefix)) continue;
                }
                if (d.isMethod()) out.add(d);
                if (out.size() >= limit) break;
            }
        } catch (Throwable t) {
            Log.e(TAG, "DexKit 查询失败: " + t);
        }
        return out;
    }

    /** 打印候选：类名#方法名签名 —— 直接抄进配置的 signature 字段 */
    public static String describe(MethodData d) {
        try {
            return d.getMethodSign();
        } catch (Throwable t) {
            return String.valueOf(d);
        }
    }

    /** 按 class#method 精确解析（配置里写死 signature 时用） */
    public static Method resolve(String signature, ClassLoader loader) {
        try {
            String cls = signature.substring(0, signature.indexOf('#'));
            String name = signature.substring(signature.indexOf('#') + 1);
            if (name.contains("(")) name = name.substring(0, name.indexOf('('));
            Class<?> c = Class.forName(cls, false, loader);
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name)) {
                    m.setAccessible(true);
                    return m;
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "解析签名失败 " + signature + ": " + t);
        }
        return null;
    }
}
