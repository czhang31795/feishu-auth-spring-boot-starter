package com.lightflow.auth.security;

import com.lightflow.auth.authority.AuthorityProvider;
import com.lightflow.auth.authority.AuthorityResolution;
import com.lightflow.auth.jwt.JwtUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT 认证过滤器:从请求头取 Bearer token → 校验解析出当前用户 → 放进 SecurityContext。
 *
 * 权限刷新:若容器里存在 {@link AuthorityProvider},每个请求会用它按 unionId 实时解析最新权限,
 * 覆盖 token 内签发时的权限(避免改了角色还要等 token 过期)。没有 AuthorityProvider 时,
 * 直接信任 token 内权限。这是把原 LightFlow 写死的 LiteAuthorityService 抽象成可插拔接口的结果。
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtUtils jwtUtils;
    private final ObjectProvider<AuthorityProvider> authorityProviderProvider;

    public JwtAuthenticationFilter(JwtUtils jwtUtils,
                                   ObjectProvider<AuthorityProvider> authorityProviderProvider) {
        this.jwtUtils = jwtUtils;
        this.authorityProviderProvider = authorityProviderProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String headerValue = request.getHeader(jwtUtils.getHeaderName());
        String token = jwtUtils.stripPrefix(headerValue);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                AuthenticatedUser parsedUser = jwtUtils.parseToken(token);
                AuthenticatedUser currentUser = resolveRealtimeAuthorities(parsedUser);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        currentUser,
                        null,
                        currentUser.getAuthorities());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (RuntimeException ex) {
                // token 非法时不要让过滤器直接炸掉,交给后面的安全入口统一返回 401。
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }

    private AuthenticatedUser resolveRealtimeAuthorities(AuthenticatedUser parsedUser) {
        AuthorityProvider authorityProvider = authorityProviderProvider.getIfAvailable();
        if (authorityProvider == null) {
            return parsedUser;
        }
        String unionId = parsedUser.getUnionId();
        if (unionId == null || unionId.isBlank()) {
            return parsedUser;
        }
        try {
            AuthorityResolution resolution = authorityProvider.resolveByUnionId(unionId);
            return AuthenticatedUser.of(
                    parsedUser.getUserId(),
                    parsedUser.getUserName(),
                    parsedUser.getNickName(),
                    parsedUser.getUnionId(),
                    parsedUser.getAvatar(),
                    resolution.roleLevel(),
                    resolution.permissions());
        } catch (RuntimeException ex) {
            log.warn("实时解析用户权限失败,回退到 token 内权限: unionId={}", unionId, ex);
            return parsedUser;
        }
    }
}
