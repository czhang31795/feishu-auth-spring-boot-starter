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

    /** 飞书 OpenAPI 域名,用于服务端换 token 和读取 user_info。 */
    private String baseUrl = "https://open.feishu.cn/open-apis";
    /** 飞书登录授权页域名,与 OpenAPI 域名不同。 */
    private String authorizeBaseUrl = "https://accounts.feishu.cn/open-apis";
    /** OAuth v2:code 换 user access token。 */
    private String oauthTokenPath = "/authen/v2/oauth/token";
    private String userInfoPath = "/authen/v1/user_info";
    /** 飞书授权页路径,用于拼前端跳转的授权 URL */
    private String authorizePath = "/authen/v1/authorize";

    private String appId = "replace-me";
    private String appSecret = "replace-me";
    /** OAuth 回调地址,必须和飞书后台配置完全一致,一般是前端 callback 路由。 */
    private String redirectUri = "http://127.0.0.1:5173/auth/feishu/callback";

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getAuthorizeBaseUrl() {
        return authorizeBaseUrl;
    }

    public void setAuthorizeBaseUrl(String authorizeBaseUrl) {
        this.authorizeBaseUrl = authorizeBaseUrl;
    }

    public String getOauthTokenPath() {
        return oauthTokenPath;
    }

    public void setOauthTokenPath(String oauthTokenPath) {
        this.oauthTokenPath = oauthTokenPath;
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
