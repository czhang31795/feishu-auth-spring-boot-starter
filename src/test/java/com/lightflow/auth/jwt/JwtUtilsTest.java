package com.lightflow.auth.jwt;

import com.lightflow.auth.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilsTest {

    @Test
    void createTokenAndParseTokenRoundTrip() {
        JwtUtils jwtUtils = new JwtUtils(testProperties());
        AuthenticatedUser user = AuthenticatedUser.of(
                7L,
                "E0007",
                "张三",
                "ou_test",
                "https://example.com/avatar.png",
                2,
                Set.of("process:definition:write"));

        AuthenticatedUser parsed = jwtUtils.parseToken(jwtUtils.createToken(user));

        assertThat(parsed.getUserId()).isEqualTo(7L);
        assertThat(parsed.getUserName()).isEqualTo("E0007");
        assertThat(parsed.getNickName()).isEqualTo("张三");
        assertThat(parsed.getUnionId()).isEqualTo("ou_test");
        assertThat(parsed.getUserType()).isEqualTo(2);
        assertThat(parsed.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_SUPER_ADMIN", "process:definition:write");
    }

    @Test
    void stripPrefixAcceptsOnlyBearerTokenShape() {
        JwtUtils jwtUtils = new JwtUtils(testProperties());

        assertThat(jwtUtils.stripPrefix("Bearer abc.def")).isEqualTo("abc.def");
        assertThat(jwtUtils.stripPrefix("Bearerabc.def")).isNull();
        assertThat(jwtUtils.stripPrefix("Basic abc.def")).isNull();
        assertThat(jwtUtils.stripPrefix("Bearer   ")).isNull();
    }

    private JwtProperties testProperties() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("0123456789012345678901234567890123456789");
        properties.setExpireMinutes(30L);
        return properties;
    }
}
