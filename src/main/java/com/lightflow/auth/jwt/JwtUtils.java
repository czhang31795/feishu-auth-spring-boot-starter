package com.lightflow.auth.jwt;

import com.lightflow.auth.security.AuthenticatedUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * JWT 的生成与解析工具。完全通用,不含业务/身份源耦合。
 *
 * - 登录成功时把当前用户信息写进 token(createToken)
 * - 请求进入时把 token 还原成当前用户(parseToken)
 * - token 被篡改/过期/签名不一致时直接抛异常,由过滤器决定丢弃。
 */
public class JwtUtils {

    private static final String CLAIM_USER_ID = "uid";
    private static final String CLAIM_USERNAME = "un";
    private static final String CLAIM_NICK_NAME = "nn";
    private static final String CLAIM_UNION_ID = "fx";
    private static final String CLAIM_AVATAR = "av";
    private static final String CLAIM_USER_TYPE = "ut";
    private static final String CLAIM_AUTHORITIES = "au";

    private final JwtProperties properties;
    private final SecretKey secretKey;

    public JwtUtils(JwtProperties properties) {
        this.properties = properties == null ? new JwtProperties() : properties;
        this.secretKey = Keys.hmacShaKeyFor(this.properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /** 给当前登录用户签发 JWT,payload 保存"最小但够用"的身份信息。 */
    public String createToken(AuthenticatedUser user) {
        long now = System.currentTimeMillis();
        long expireAt = now + properties.getExpireMinutes() * 60_000L;

        String authorities = user.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .collect(Collectors.joining(","));

        return Jwts.builder()
                .setIssuer(properties.getIssuer())
                .setSubject(user.getUsername())
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(expireAt))
                .claim(CLAIM_USER_ID, user.getUserId())
                .claim(CLAIM_USERNAME, user.getUserName())
                .claim(CLAIM_NICK_NAME, user.getNickName())
                .claim(CLAIM_UNION_ID, user.getUnionId())
                .claim(CLAIM_AVATAR, user.getAvatar())
                .claim(CLAIM_USER_TYPE, user.getUserType())
                .claim(CLAIM_AUTHORITIES, authorities)
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /** 从 token 还原当前登录用户;非法 token 抛异常。 */
    public AuthenticatedUser parseToken(String token) {
        Jws<Claims> jws = Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token);

        Claims claims = jws.getBody();
        Long userId = claims.get(CLAIM_USER_ID, Long.class);
        String userName = claims.get(CLAIM_USERNAME, String.class);
        String nickName = claims.get(CLAIM_NICK_NAME, String.class);
        String unionId = claims.get(CLAIM_UNION_ID, String.class);
        String avatar = claims.get(CLAIM_AVATAR, String.class);
        Integer userType = parseIntegerClaim(claims.get(CLAIM_USER_TYPE));
        String authoritiesValue = claims.get(CLAIM_AUTHORITIES, String.class);

        Set<String> authorities = new LinkedHashSet<>();
        if (authoritiesValue != null && !authoritiesValue.isBlank()) {
            for (String authority : authoritiesValue.split(",")) {
                if (!authority.isBlank()) {
                    authorities.add(authority.trim());
                }
            }
        }
        return AuthenticatedUser.of(userId, userName, nickName, unionId, avatar, userType, authorities);
    }

    private Integer parseIntegerClaim(Object claimValue) {
        if (claimValue == null) {
            return 0;
        }
        if (claimValue instanceof Number number) {
            return number.intValue();
        }
        if (claimValue instanceof String text && !text.isBlank()) {
            return Integer.parseInt(text.trim());
        }
        return 0;
    }

    /**
     * 去掉请求头前缀,只保留真正的 JWT。严格只接受规范的 "Bearer &lt;token&gt;" 形式
     * (前缀开头 + 至少一个空白 + 非空 token),"BearerXYZ" 这种长得像的会被拒。
     */
    public String stripPrefix(String headerValue) {
        if (headerValue == null || headerValue.isBlank()) {
            return null;
        }
        String prefix = properties.getTokenPrefix();
        String trimmed = headerValue.trim();
        if (!trimmed.startsWith(prefix)) {
            return null;
        }
        if (trimmed.length() == prefix.length()) {
            return null;
        }
        if (!Character.isWhitespace(trimmed.charAt(prefix.length()))) {
            return null;
        }
        String token = trimmed.substring(prefix.length()).trim();
        return token.isEmpty() ? null : token;
    }

    public String getHeaderName() {
        return properties.getHeaderName();
    }

    public String getTokenPrefix() {
        return properties.getTokenPrefix();
    }
}
