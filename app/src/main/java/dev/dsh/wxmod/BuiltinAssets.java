package dev.dsh.wxmod;

/** 内置默认配置：和 assets/wx_hooks.json 保持同步（build 时由 gradle 任务生成，也可以手改） */
public final class BuiltinAssets {
    public static final String JSON = "{"
            + "\"probe\":true,"
            + "\"rules\":["
            + "{\"id\":\"revoke\",\"enabled\":true,\"mode\":\"log\",\"classPrefix\":\"com.tencent.mm\","
            + "\"strings\":[\"撤回了一条消息\",\"你撤回了一条消息\"],\"note\":\"防撤回：先探针定位真正处理撤回的方法\"},"
            + "{\"id\":\"ad\",\"enabled\":true,\"mode\":\"log\",\"classPrefix\":\"com.tencent.mm\","
            + "\"strings\":[\"广告\",\"跳过广告\"],\"note\":\"广告链定位\"}"
            + "]}";
}
