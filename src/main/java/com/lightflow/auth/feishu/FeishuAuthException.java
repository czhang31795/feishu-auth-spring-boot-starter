package com.lightflow.auth.feishu;

/**
 * 飞书开放平台调用失败。
 *
 * 用独立异常区分「飞书接口/配置问题」和「业务用户未登记」,方便 Web 层映射成 502。
 */
public class FeishuAuthException extends RuntimeException {

    public FeishuAuthException(String message) {
        super(message);
    }

    public FeishuAuthException(String message, Throwable cause) {
        super(message, cause);
    }
}
