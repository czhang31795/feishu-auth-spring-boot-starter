package com.lightflow.auth.feishu;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 飞书开放平台「认证」接入配置。前缀 app.auth.feishu。
 *
 * 注意:只保留登录认证需要的字段(appId/secret/redirectUri + 各 API path)。
 * 原 LightFlow 的 FeishuProperties 还混了一堆业务字段(folderToken/cardId 等),
 * 那些不属于认证库,留在各自系统里。
 */
@ConfigurationProperties(prefix = "app.auth.feishu")
public class FeishuProperties {

    private String baseUrl = "https://open.feishu.cn/open-apis";
    private String tenantAccessTokenPath = "/auth/v3/tenant_access_token/internal";
    private String oidcAccessTokenPath = "/authen/v1/oidc/access_token";
    private String userInfoPath = "/authen/v1/user_info";
    /** 飞书授权页路径,用于拼前端跳转的授权 URL */
    private String authorizePath = "/authen/v1/index";

    private String appId = "replace-me";
    private String appSecret = "replace-me";
    /** OAuth 回调地址,前端拿到 code 后回到这里 */
    private String redirectUri = "http://127.0.0.1:5173";

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getTenantAccessTokenPath() {
        return tenantAccessTokenPath;
    }

    public void setTenantAccessTokenPath(String tenantAccessTokenPath) {
        this.tenantAccessTokenPath = tenantAccessTokenPath;
    }

    public String getOidcAccessTokenPath() {
        return oidcAccessTokenPath;
    }

    public void setOidcAccessTokenPath(String oidcAccessTokenPath) {
        this.oidcAccessTokenPath = oidcAccessTokenPath;
    }

    public String getUserInfoPath() {
        return userInfoPath;
    }

    public void setUserInfoPath(String userInfoPath) {
        this.userInfoPath = userInfoPath;
    }

    public String getAuthorizePath() {
        return authorizePath;
    }

    public void setAuthorizePath(String authorizePath) {
        this.authorizePath = authorizePath;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getAppSecret() {
        return appSecret;
    }

    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }
}
