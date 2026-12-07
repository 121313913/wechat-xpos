package dev.dsh.wxmod;

import android.util.Log;

import org.luckypray.dexkit.DexKitBridge;
import org.luckypray.dexkit.query.FindMethod;
import org.luckypray.dexkit.query.matchers.MethodMatcher;
import org.luckypray.dexkit.result.MethodData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 用 DexKit 在微信 dex 里按"字符串常量"反查方法 —— 这就是抖牛那类模块里面
 * libdexkit.so 干的事：微信每个版本都会混淆类名，但界面文案（"撤回了一条消息"）
 * 不会变，所以字符串是最稳的锚点。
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
            MethodMatcher matcher = MethodMatcher.create().usingStrings(strings);
            if (classPrefix != null && !classPrefix.isEmpty()) {
                matcher = matcher.inClass(classPrefix);   // 前缀过滤，缩小搜索范围
            }
            List<MethodData> all = bridge.findMethod(FindMethod.create().matcher(matcher));
            for (int i = 0; i < all.size() && i < limit; i++) {
                out.add(all.get(i));
            }
        } catch (Throwable t) {
            Log.e(TAG, "DexKit 查询失败: " + t);
        }
        return out;
    }

    /** 打印候选：类名#方法名(参数) —— 直接抄进配置的 signature 字段 */
    public static String describe(MethodData d) {
        try {
            return d.getDeclaredClass().getName() + "#" + d.getName() + "(" + d.getDescriptor() + ")";
        } catch (Throwable t) {
            return String.valueOf(d);
        }
    }

    /** 按 class#method 精确解析（配置里写死 signature 时用） */
    public static java.lang.reflect.Method resolve(String signature, ClassLoader loader) {
        try {
            String cls = signature.substring(0, signature.indexOf('#'));
            String name = signature.substring(signature.indexOf('#') + 1);
            if (name.contains("(")) name = name.substring(0, name.indexOf('('));
            Class<?> c = Class.forName(cls, false, loader);
            for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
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
