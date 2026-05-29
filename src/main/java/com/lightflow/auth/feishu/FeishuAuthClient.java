package com.lightflow.auth.feishu;

/**
 * 飞书身份换取接口:把"飞书授权 code"换成用户资料。
 *
 * 抽成接口便于:单测用假实现、生产用 {@link RestFeishuAuthClient} 真实 HTTP 调用、
 * 或使用方自定义(比如对接飞书企业自建应用的不同链路)。
 */
public interface FeishuAuthClient {

    /** 根据飞书授权 code 读取当前用户资料。 */
    FeishuUserProfile fetchUserProfile(String code);
}
