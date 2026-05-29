package com.lightflow.auth.exception;

/**
 * 登录/身份校验失败异常。
 *
 * 库内在「飞书资料不完整」「用户未登记/已离职」「unionId 为空」等场景抛出。
 * 使用方可在自己的全局异常处理器里捕获它,映射成 401 之类的统一返回。
 */
public class AuthenticationFailedException extends RuntimeException {

    public AuthenticationFailedException(String message) {
        super(message);
    }
}
