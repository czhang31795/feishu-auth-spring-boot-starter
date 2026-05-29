package com.lightflow.auth.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置。前缀 app.auth.jwt(库统一在 app.auth.* 下聚合飞书/角色等配置)。
 *
 * 只负责"把配置读进来",不生成/解析 token(那是 {@link JwtUtils} 的事)。
 * 默认值是中性占位,使用方务必在自己的 application.yml 覆盖 secret。
 */
@ConfigurationProperties(prefix = "app.auth.jwt")
public class JwtProperties {

    /** 请求头名字,前端把 token 放这里,例 Authorization: Bearer xxx */
    private String headerName = "Authorization";

    /** token 前缀,行业惯例 Bearer */
    private String tokenPrefix = "Bearer";

    /** 签发者,主要用于调试/排查 token 来源 */
    private String issuer = "feishu-auth-starter";

    /** HMAC 签名密钥。生产务必覆盖成足够长的随机串,且各环境一致。 */
    private String secret = "please-change-this-jwt-secret-to-a-long-random-string-0001";

    /** token 有效期(分钟) */
    private Long expireMinutes = 120L;

    public String getHeaderName() {
        return headerName;
    }

    public void setHeaderName(String headerName) {
        this.headerName = headerName;
    }

    public String getTokenPrefix() {
        return tokenPrefix;
    }

    public void setTokenPrefix(String tokenPrefix) {
        this.tokenPrefix = tokenPrefix;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public Long getExpireMinutes() {
        return expireMinutes;
    }

    public void setExpireMinutes(Long expireMinutes) {
        this.expireMinutes = expireMinutes;
    }
}
