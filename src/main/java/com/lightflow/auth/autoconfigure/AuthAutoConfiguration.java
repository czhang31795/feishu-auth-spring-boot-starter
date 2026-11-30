package com.lightflow.auth.autoconfigure;

import com.lightflow.auth.authority.AuthorityProvider;
import com.lightflow.auth.feishu.FeishuAuthClient;
import com.lightflow.auth.feishu.FeishuProperties;
import com.lightflow.auth.feishu.RestFeishuAuthClient;
import com.lightflow.auth.jwt.JwtProperties;
import com.lightflow.auth.jwt.JwtUtils;
import com.lightflow.auth.security.CurrentUserAccessor;
import com.lightflow.auth.security.JwtAuthenticationFilter;
import com.lightflow.auth.security.SecurityContextCurrentUserAccessor;
import com.lightflow.auth.service.AuthService;
import com.lightflow.auth.service.AuthServiceImpl;
import com.lightflow.auth.user.DefaultUserProfileProvider;
import com.lightflow.auth.user.UserAttributeProvider;
import com.lightflow.auth.user.UserProfileProvider;
import com.lightflow.auth.web.AuthController;
import com.lightflow.auth.web.AuthExceptionHandler;
import com.lightflow.auth.web.FeishuAuthorizeController;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestTemplate;

/**
 * 认证自动装配。使用方加了本 starter 依赖即自动生效,无需组件扫描库的包。
 *
 * 注册的 Bean 都带 @ConditionalOnMissingBean,使用方都能自定义覆盖:
 *   核心层:
 *     - JwtUtils:JWT 签发/校验
 *     - CurrentUserAccessor:读当前登录用户
 *     - JwtAuthenticationFilter:JWT 认证过滤器(AuthorityProvider 可选注入,实时刷新权限)
 *   身份/登录层:
 *     - FeishuAuthClient:飞书 code→资料(默认 RestFeishuAuthClient,真实 HTTP 调用)
 *     - UserProfileProvider:unionId→用户主体(默认 DefaultUserProfileProvider,信任飞书资料)
 *     - AuthService:登录编排
 *   Web 层(仅 Web 应用):
 *     - AuthController:/fsLogin、/getFsInfo、/dev/switchUserByUnionId
 *     - FeishuAuthorizeController:/fs/get_authorizeUrl_v1
 *     - AuthExceptionHandler:库内登录接口默认异常映射
 *
 * 注意:本类只注册 Bean,不替使用方配置 SecurityFilterChain——放行哪些路径、过滤器挂载顺序
 * 各系统差异大,由使用方自己的 SecurityConfig 决定(把 JwtAuthenticationFilter 加到链上即可)。
 */
@AutoConfiguration
@EnableConfigurationProperties({JwtProperties.class, FeishuProperties.class})
public class AuthAutoConfiguration {

    // ------------------------------------------------------------------ 核心层

    @Bean
    @ConditionalOnMissingBean
    public JwtUtils jwtUtils(JwtProperties jwtProperties) {
        return new JwtUtils(jwtProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    public CurrentUserAccessor currentUserAccessor() {
        return new SecurityContextCurrentUserAccessor();
    }

    @Bean
    @ConditionalOnMissingBean
    public JwtAuthenticationFilter jwtAuthenticationFilter(
            JwtUtils jwtUtils,
            ObjectProvider<AuthorityProvider> authorityProviderProvider) {
        return new JwtAuthenticationFilter(jwtUtils, authorityProviderProvider);
    }

    // ------------------------------------------------------------- 身份/登录层

    @Bean
    @ConditionalOnMissingBean
    public FeishuAuthClient feishuAuthClient(FeishuProperties feishuProperties) {
        // 内部自备 RestTemplate,避免往使用方容器塞一个全局 RestTemplate 造成意外。
        return new RestFeishuAuthClient(new RestTemplate(), feishuProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    public UserProfileProvider userProfileProvider() {
        return new DefaultUserProfileProvider();
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthService authService(
            FeishuAuthClient feishuAuthClient,
            UserProfileProvider userProfileProvider,
            ObjectProvider<AuthorityProvider> authorityProviderProvider,
            ObjectProvider<UserAttributeProvider> userAttributeProviderProvider,
            JwtUtils jwtUtils,
            CurrentUserAccessor currentUserAccessor) {
        return new AuthServiceImpl(
                feishuAuthClient, userProfileProvider, authorityProviderProvider,
                userAttributeProviderProvider, jwtUtils, currentUserAccessor);
    }

    // ---------------------------------------------------------------- Web 层

    @Bean
    @ConditionalOnWebApplication
    @ConditionalOnMissingBean
    public AuthController authController(
            AuthService authService,
            Environment environment,
            CurrentUserAccessor currentUserAccessor) {
        return new AuthController(authService, environment, currentUserAccessor);
    }

    @Bean
    @ConditionalOnWebApplication
    @ConditionalOnMissingBean
    public FeishuAuthorizeController feishuAuthorizeController(
            ObjectProvider<FeishuProperties> feishuPropertiesProvider) {
        return new FeishuAuthorizeController(feishuPropertiesProvider);
    }

    @Bean
    @ConditionalOnWebApplication
    @ConditionalOnMissingBean
    public AuthExceptionHandler authExceptionHandler() {
        return new AuthExceptionHandler();
    }
}
