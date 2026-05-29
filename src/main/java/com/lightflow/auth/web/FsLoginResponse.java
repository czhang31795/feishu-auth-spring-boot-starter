package com.lightflow.auth.web;

/**
 * 飞书登录返回壳:在通用 {@code {code,data,msg}} 之外,顶层再带一个 token,
 * 方便前端登录页直接读取。沿用 LightFlow 既有字段,迁移时前端无需改。
 */
public class FsLoginResponse {

    private int code;
    private Object data;
    private String msg;
    private String token;

    public static FsLoginResponse success(String token) {
        FsLoginResponse response = new FsLoginResponse();
        response.setCode(200);
        response.setMsg("success");
        response.setToken(token);
        response.setData(null);
        return response;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}
