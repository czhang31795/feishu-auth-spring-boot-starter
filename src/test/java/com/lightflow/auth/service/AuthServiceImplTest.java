package com.lightflow.auth.service;

import com.lightflow.auth.authority.AuthorityProvider;
import com.lightflow.auth.authority.AuthorityResolution;
import com.lightflow.auth.feishu.FeishuAuthClient;
import com.lightflow.auth.feishu.FeishuUserProfile;
import com.lightflow.auth.jwt.JwtProperties;
import com.lightflow.auth.jwt.JwtUtils;
import com.lightflow.auth.security.AuthenticatedUser;
import com.lightflow.auth.security.CurrentUserAccessor;
import com.lightflow.auth.user.AppUser;
import com.lightflow.auth.user.UserAttributeProvider;
import com.lightflow.auth.user.UserProfileProvider;
import com.lightflow.auth.web.UserInfoResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.GrantedAuthority;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceImplTest {

    @Test
    void fsLoginUsesFeishuProfileUserProviderAuthorityProviderAndSignsToken() {
        JwtUtils jwtUtils = new JwtUtils(testJwtProperties());
        AuthServiceImpl service = new AuthServiceImpl(
                fakeFeishuAuthClient(),
                fakeUserProfileProvider(),
                objectProvider((AuthorityProvider) unionId -> new AuthorityResolution(2, Set.of("system:rbac:manage"))),
                emptyObjectProvider(),
                jwtUtils,
                noCurrentUserAccessor());

        AuthenticatedUser parsed = jwtUtils.parseToken(service.fsLogin("auth-code"));

        assertThat(parsed.getUserId()).isEqualTo(42L);
        assertThat(parsed.getUserName()).isEqualTo("E0042");
        assertThat(parsed.getUnionId()).isEqualTo("ou_42");
        assertThat(parsed.getUserType()).isEqualTo(2);
        assertThat(parsed.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_SUPER_ADMIN", "system:rbac:manage");
    }

    @Test
    void getFsInfoCanAttachRealtimeRoleAndAttributes() {
        AuthenticatedUser current = AuthenticatedUser.of(
                42L,
                "E0042",
                "李四",
                "ou_42",
                null,
                0,
                Set.of());
        CurrentUserAccessor currentUserAccessor = new CurrentUserAccessor() {
            @Override
            public AuthenticatedUser currentUser() {
                return current;
            }

            @Override
            public Long currentUserId() {
                return current.getUserId();
            }
        };
        AuthServiceImpl service = new AuthServiceImpl(
                fakeFeishuAuthClient(),
                fakeUserProfileProvider(),
                objectProvider((AuthorityProvider) unionId -> new AuthorityResolution(1, Set.of("process:definition:write"))),
                objectProvider((UserAttributeProvider) unionId -> Map.of("pkDept", "光学室")),
                new JwtUtils(testJwtProperties()),
                currentUserAccessor);

        UserInfoResponse response = service.getFsInfo();

        assertThat(response.getUnionId()).isEqualTo("ou_42");
        assertThat(response.getRoleLevel()).isEqualTo(1);
        assertThat(response.getAttributes()).containsEntry("pkDept", "光学室");
    }

    @SuppressWarnings("unchecked")
    private <T> ObjectProvider<T> objectProvider(T value) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(value);
        return provider;
    }

    @SuppressWarnings("unchecked")
    private <T> ObjectProvider<T> emptyObjectProvider() {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        return provider;
    }

    private FeishuAuthClient fakeFeishuAuthClient() {
        return code -> new FeishuUserProfile("ou_42", "李四", null, "E0042");
    }

    private UserProfileProvider fakeUserProfileProvider() {
        return (unionId, profile) -> new AppUser(42L, "E0042", "李四", unionId, null, "E0042");
    }

    private CurrentUserAccessor noCurrentUserAccessor() {
        return new CurrentUserAccessor() {
            @Override
            public AuthenticatedUser currentUser() {
                throw new IllegalStateException("not needed");
            }

            @Override
            public Long currentUserId() {
                throw new IllegalStateException("not needed");
            }
        };
    }

    private JwtProperties testJwtProperties() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("0123456789012345678901234567890123456789");
        properties.setExpireMinutes(30L);
        return properties;
    }
}
