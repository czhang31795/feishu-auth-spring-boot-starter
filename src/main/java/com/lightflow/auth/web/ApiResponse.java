package com.lightflow.auth.web;

/**
 * 通用接口返回壳 {@code {code, data, msg}}。
 *
 * 沿用 LightFlow 既有约定(成功 code=200, msg="success"),好让现有前端登录拦截器不用改。
 * 使用方若已有自己的统一返回壳,可自定义对应 Controller 覆盖库内默认实现。
 */
public record ApiResponse<T>(int code, T data, String msg) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(200, data, "success");
    }

    public static ApiResponse<Void> success() {
        return new ApiResponse<>(200, null, "success");
    }

    public static ApiResponse<Void> error(String msg) {
        return new ApiResponse<>(500, null, msg);
    }

    public static ApiResponse<Void> failure(int code, String msg) {
        return new ApiResponse<>(code, null, msg);
    }
}
