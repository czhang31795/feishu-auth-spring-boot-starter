package com.lightflow.auth.authority;

import java.util.Set;

/**
 * 登录态权限解析结果:角色等级 + 权限码集合。
 *
 * roleLevel 约定(三角色):0 普通用户 / 1 管理员 / 2 超管。
 * permissions 是细粒度权限码集合(可为空,纯靠 roleLevel 推导时给空集)。
 */
public record AuthorityResolution(int roleLevel, Set<String> permissions) {
}
