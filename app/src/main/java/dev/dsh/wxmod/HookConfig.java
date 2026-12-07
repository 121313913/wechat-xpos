package dev.dsh.wxmod;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 配置加载：优先 /data/local/tmp/wxmod.json（root 可覆盖，改完不用重装模块），
 * 否则回退到 APK 内置 assets/wx_hooks.json。
 *
 * 这样定位到正确的类/方法后，直接把签名写进配置就能钉死，不必改代码重编译。
 */
public final class HookConfig {

    private static final String TAG = "WxMod";
    private static final String OVERRIDE = "/data/local/tmp/wxmod.json";

    public boolean probe = true;          // 探针模式：只找候选并打日志，不拦截
    public final List<Rule> rules = new ArrayList<>();

    public static final class Rule {
        public String id = "rule";
        public boolean enabled = true;
        /** skip = 不执行原方法；after = 执行后改返回值；log = 只记录 */
        public String mode = "log";
        /** 精确方法签名，如 com.tencent.mm.storage.xx#y(int) —— 命中则跳过字符串搜索 */
        public String signature;
        /** 字符串定位：在 dex 里找"用到这些字符串的方法" */
        public List<String> strings = new ArrayList<>();
        /** 限定包/类前缀，缩小搜索面，可空 */
        public String classPrefix;
        public String note = "";
    }

    public static HookConfig load() {
        HookConfig cfg = new HookConfig();
        String raw = readOverride();
        if (raw == null) {
            raw = readAsset();
        }
        if (raw == null) {
            Log.w(TAG, "没有可用配置，走探针模式");
            return cfg;
        }
        try {
            JSONObject o = new JSONObject(raw);
            cfg.probe = o.optBoolean("probe", true);
            JSONArray arr = o.optJSONArray("rules");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject r = arr.getJSONObject(i);
                    Rule rule = new Rule();
                    rule.id = r.optString("id", "rule" + i);
                    rule.enabled = r.optBoolean("enabled", true);
                    rule.mode = r.optString("mode", "log");
                    rule.signature = r.optString("signature", null);
                    rule.classPrefix = r.optString("classPrefix", null);
                    rule.note = r.optString("note", "");
                    JSONArray ss = r.optJSONArray("strings");
                    if (ss != null) {
                        for (int j = 0; j < ss.length(); j++) {
                            rule.strings.add(ss.getString(j));
                        }
                    }
                    cfg.rules.add(rule);
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "配置解析失败: " + t);
        }
        return cfg;
    }

    private static String readOverride() {
        try {
            File f = new File(OVERRIDE);
            if (!f.canRead()) return null;
            try (InputStream in = new FileInputStream(f)) {
                return slurp(in);
            }
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * 读模块自己 APK 里的 assets/wx_hooks.json。
     * 运行在被注入的微信进程里，拿不到模块的 Context，只能从代码来源推断自身 APK 路径；
     * 失败就退回编译期内置的 BuiltinAssets.JSON。
     */
    private static String readAsset() {
        try {
            java.security.CodeSource cs = HookConfig.class.getProtectionDomain().getCodeSource();
            if (cs != null && cs.getLocation() != null) {
                String self = cs.getLocation().getPath();
                if (self.startsWith("file:")) self = self.substring(5);
                try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(self)) {
                    java.util.zip.ZipEntry e = zip.getEntry("assets/wx_hooks.json");
                    if (e != null) {
                        try (InputStream in = zip.getInputStream(e)) {
                            return slurp(in);
                        }
                    }
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "读自身 assets 失败，用内置配置: " + t);
        }
        return BuiltinAssets.JSON;
    }

    private static String slurp(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        return bos.toString("UTF-8");
    }
}
