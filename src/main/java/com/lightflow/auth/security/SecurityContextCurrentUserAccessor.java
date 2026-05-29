package com.lightflow.auth.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 基于 Spring Security 上下文的当前用户访问器(默认实现)。
 * JWT 过滤器把用户放进 SecurityContext,这里读出来——把"认证"和"业务读当前用户"解耦。
 *
 * 由 AuthAutoConfiguration 以 @ConditionalOnMissingBean 注册,使用方可自定义覆盖。
 */
public class SecurityContextCurrentUserAccessor implements CurrentUserAccessor {

    @Override
    public AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser currentUser)) {
            throw new IllegalStateException("当前请求没有已认证用户");
        }
        return currentUser;
    }

    @Override
    public Long currentUserId() {
        return currentUser().getUserId();
    }
}
