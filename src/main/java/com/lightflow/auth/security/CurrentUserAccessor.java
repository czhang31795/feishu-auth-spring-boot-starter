package com.lightflow.auth.security;

/**
 * 当前用户访问器。业务代码只依赖"当前登录用户是谁",不直接碰 SecurityContextHolder。
 */
public interface CurrentUserAccessor {

    /** 获取当前登录用户。无已认证用户时抛 IllegalStateException。 */
    AuthenticatedUser currentUser();

    /** 只取当前登录用户 ID(最常用、最稳定的身份键)。 */
    Long currentUserId();
}
