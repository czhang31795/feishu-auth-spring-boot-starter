package com.lightflow.auth.service;

import com.lightflow.auth.authority.AuthorityProvider;
import com.lightflow.auth.authority.AuthorityResolution;
import com.lightflow.auth.exception.AuthenticationFailedException;
import com.lightflow.auth.feishu.FeishuAuthClient;
import com.lightflow.auth.feishu.FeishuUserProfile;
import com.lightflow.auth.jwt.JwtUtils;
import com.lightflow.auth.security.AuthenticatedUser;
import com.lightflow.auth.security.CurrentUserAccessor;
import com.lightflow.auth.user.AppUser;
import com.lightflow.auth.user.UserAttributeProvider;
import com.lightflow.auth.user.UserProfileProvider;
import com.lightflow.auth.web.UserInfoResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;
import java.util.Set;

/**
 * 登录编排:把几块可插拔能力拼起来——
 *   飞书 code → {@link FeishuAuthClient} 换资料 → {@link UserProfileProvider} 校验/解析用户主体
 *   → {@link AuthorityProvider} 解析角色权限 → {@link JwtUtils} 签 token。
 *
 * 三个扩展点(FeishuAuthClient / UserProfileProvider / AuthorityProvider)都来自容器,
 * 使用方各自替换即可,本类不含任何具体身份源/权限源耦合。
 *
 * AuthorityProvider 是可选的(用 ObjectProvider 注入):没有时按 0 级(普通用户)签发,
 * 与 {@code JwtAuthenticationFilter}「无 Provider 则信任 token 权限」的策略一致。
 *
 * 由 AuthAutoConfiguration 注册(@ConditionalOnMissingBean),使用方可换自定义实现。
 */
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final FeishuAuthClient feishuAuthClient;
    private final UserProfileProvider userProfileProvider;
    private final ObjectProvider<AuthorityProvider> authorityProviderProvider;
    private final ObjectProvider<UserAttributeProvider> userAttributeProviderProvider;
    private final JwtUtils jwtUtils;
    private final CurrentUserAccessor currentUserAccessor;

    public AuthServiceImpl(
            FeishuAuthClient feishuAuthClient,
            UserProfileProvider userProfileProvider,
            ObjectProvider<AuthorityProvider> authorityProviderProvider,
            ObjectProvider<UserAttributeProvider> userAttributeProviderProvider,
            JwtUtils jwtUtils,
            CurrentUserAccessor currentUserAccessor) {
        this.feishuAuthClient = feishuAuthClient;
        this.userProfileProvider = userProfileProvider;
        this.authorityProviderProvider = authorityProviderProvider;
        this.userAttributeProviderProvider = userAttributeProviderProvider;
        this.jwtUtils = jwtUtils;
        this.currentUserAccessor = currentUserAccessor;
    }

    @Override
    public String fsLogin(String code) {
        FeishuUserProfile profile = feishuAuthClient.fetchUserProfile(code);
        if (profile == null || isBlank(profile.unionId())) {
            throw new AuthenticationFailedException("飞书返回的用户信息不完整");
        }
        AppUser appUser = userProfileProvider.resolve(profile.unionId(), profile);
        if (appUser == null) {
            throw new AuthenticationFailedException("用户未登记或已离职");
        }
        return jwtUtils.createToken(toAuthenticatedUser(appUser));
    }

    @Override
    public UserInfoResponse getFsInfo() {
        // currentUser() 在无已认证用户时抛 IllegalStateException——交给上层 401 处理。
        AuthenticatedUser currentUser = currentUserAccessor.currentUser();
        int roleLevel = currentUser.getUserType() == null ? 0 : currentUser.getUserType();
        // 有 AuthorityProvider 时实时刷新角色等级(可能刚被改过),失败则回退到 token 内角色。
        AuthorityProvider authorityProvider = authorityProviderProvider.getIfAvailable();
        String unionId = currentUser.getUnionId();
        if (authorityProvider != null && unionId != null && !unionId.isBlank()) {
            try {
                AuthorityResolution resolution = authorityProvider.resolveByUnionId(unionId);
                if (resolution != null) {
                    roleLevel = resolution.roleLevel();
                }
            } catch (RuntimeException ex) {
                log.warn("getFsInfo 实时解析角色失败,回退到 token 内角色: unionId={}", unionId, ex);
            }
        }
        // 有 UserAttributeProvider 时附带业务属性(科室等)下发,供前端 UI 门控;无 Provider/失败则不带。
        Map<String, Object> attributes = resolveAttributes(unionId);
        return UserInfoResponse.fromCurrentUser(currentUser, roleLevel, attributes);
    }

    private Map<String, Object> resolveAttributes(String unionId) {
        UserAttributeProvider provider = userAttributeProviderProvider.getIfAvailable();
        if (provider == null || unionId == null || unionId.isBlank()) {
            return null;
        }
        try {
            return provider.attributesByUnionId(unionId);
        } catch (RuntimeException ex) {
            log.warn("getFsInfo 解析用户附加属性失败,忽略: unionId={}", unionId, ex);
            return null;
        }
    }

    @Override
    public String devSwitchUserByUnionId(String unionId) {
        if (isBlank(unionId)) {
            throw new AuthenticationFailedException("unionId不能为空");
        }
        String normalizedUnionId = unionId.trim();
        AppUser appUser = userProfileProvider.resolve(normalizedUnionId, null);
        if (appUser == null) {
            throw new AuthenticationFailedException("用户未登记或已离职");
        }
        return jwtUtils.createToken(toAuthenticatedUser(appUser));
    }

    /** AppUser + 实时权限 → Spring Security principal,再交给 JwtUtils 签发。 */
    private AuthenticatedUser toAuthenticatedUser(AppUser appUser) {
        AuthorityResolution authority = resolveAuthority(appUser.unionId());
        Long userId = appUser.userId() == null ? 0L : appUser.userId();
        return AuthenticatedUser.of(
                userId,
                appUser.userName(),
                appUser.nickName(),
                appUser.unionId(),
                appUser.avatar(),
                authority.roleLevel(),
                authority.permissions());
    }

    private AuthorityResolution resolveAuthority(String unionId) {
        AuthorityProvider authorityProvider = authorityProviderProvider.getIfAvailable();
        if (authorityProvider != null && unionId != null && !unionId.isBlank()) {
            AuthorityResolution resolution = authorityProvider.resolveByUnionId(unionId);
            if (resolution != null) {
                return resolution;
            }
        }
        // 没有权限源:默认普通用户。AuthenticatedUser.of 会据 roleLevel 补默认 ROLE_。
        return new AuthorityResolution(0, Set.of());
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
