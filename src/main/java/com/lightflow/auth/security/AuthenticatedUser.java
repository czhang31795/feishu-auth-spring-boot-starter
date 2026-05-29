package com.lightflow.auth.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 当前登录用户的安全视图(Spring Security principal)。
 *
 * JWT 过滤器把 token 解析成这个对象放进 SecurityContext,业务层通过 CurrentUserAccessor 读它,
 * 不需要到处传 userId。完全通用,不含任何业务/身份源耦合。
 *
 * userType 与默认角色的约定(三角色 RBAC):
 *   >=2 → ROLE_SUPER_ADMIN;  ==1 → ROLE_ADMIN;  其它 → ROLE_USER。
 * 这套约定可被使用方通过自定义 AuthorityProvider 返回的权限码覆盖/扩展。
 */
public class AuthenticatedUser implements UserDetails {

    private final Long userId;
    private final String userName;
    private final String nickName;
    private final String unionId;
    private final String avatar;
    private final Integer userType;
    private final Set<GrantedAuthority> authorities;

    public AuthenticatedUser(Long userId, String userName, String nickName, String unionId, String avatar,
                             Integer userType, Set<GrantedAuthority> authorities) {
        this.userId = userId;
        this.userName = userName;
        this.nickName = nickName;
        this.unionId = unionId;
        this.avatar = avatar;
        this.userType = userType == null ? 0 : userType;
        this.authorities = authorities == null ? new LinkedHashSet<>() : new LinkedHashSet<>(authorities);
    }

    public static AuthenticatedUser of(Long userId, String userName, String nickName, String unionId, String avatar,
                                       Set<String> authorities) {
        return of(userId, userName, nickName, unionId, avatar, 0, authorities);
    }

    public static AuthenticatedUser of(Long userId, String userName, String nickName, String unionId, String avatar,
                                       Integer userType, Set<String> authorities) {
        Set<GrantedAuthority> grantedAuthorities = new LinkedHashSet<>();
        if (authorities != null) {
            for (String authority : authorities) {
                if (authority != null && !authority.isBlank()) {
                    grantedAuthorities.add(new SimpleGrantedAuthority(authority.trim()));
                }
            }
        }
        int roleByType = userType == null ? 0 : userType;
        String defaultRole = defaultRoleByUserType(roleByType);
        boolean hasDefaultRole = grantedAuthorities.stream()
                .anyMatch(authority -> authority.getAuthority().equals(defaultRole));
        if (!hasDefaultRole) {
            grantedAuthorities.add(new SimpleGrantedAuthority(defaultRole));
        }
        return new AuthenticatedUser(userId, userName, nickName, unionId, avatar, roleByType, grantedAuthorities);
    }

    private static String defaultRoleByUserType(int userType) {
        if (userType >= 2) {
            return "ROLE_SUPER_ADMIN";
        }
        if (userType == 1) {
            return "ROLE_ADMIN";
        }
        return "ROLE_USER";
    }

    public Long getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getNickName() {
        return nickName;
    }

    public String getUnionId() {
        return unionId;
    }

    public String getAvatar() {
        return avatar;
    }

    public Integer getUserType() {
        return userType;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return userName;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public String toString() {
        return "AuthenticatedUser{" +
                "userId=" + userId +
                ", userName='" + userName + '\'' +
                ", nickName='" + nickName + '\'' +
                ", unionId='" + unionId + '\'' +
                ", avatar='" + avatar + '\'' +
                ", userType=" + userType +
                ", authorities=" + authorities.stream().map(GrantedAuthority::getAuthority).collect(Collectors.toList()) +
                '}';
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, userName, unionId, userType);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof AuthenticatedUser other)) {
            return false;
        }
        return Objects.equals(userId, other.userId)
                && Objects.equals(userName, other.userName)
                && Objects.equals(unionId, other.unionId)
                && Objects.equals(userType, other.userType);
    }
}
