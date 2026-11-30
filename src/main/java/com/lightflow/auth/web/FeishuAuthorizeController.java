package com.lightflow.auth.web;

import com.lightflow.auth.feishu.FeishuProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 飞书授权入口控制器。
 *
 * 前端登录页在真正跳转到飞书前,先调用 /fs/get_authorizeUrl_v1 拿授权地址——
 * appId / redirectUri / authorizePath 统一由后端配置管理,授权路径变化时只改后端一处。
 *
 * 由 AuthAutoConfiguration 以 @Bean 注册;使用方提供同类型 Bean 即可覆盖。
 */
@RestController
@RequestMapping("/fs")
public class FeishuAuthorizeController {

    private final FeishuProperties feishuProperties;

    public FeishuAuthorizeController(ObjectProvider<FeishuProperties> feishuPropertiesProvider) {
        // 切片测试可能不装 @ConfigurationProperties bean,这里回退默认值更稳。
        FeishuProperties properties = feishuPropertiesProvider.getIfAvailable();
        this.feishuProperties = properties == null ? new FeishuProperties() : properties;
    }

    /** 返回飞书授权地址(沿用旧接口名,前端登录调用点零改动)。 */
    @GetMapping("/get_authorizeUrl_v1")
    public ApiResponse<String> getAuthorizeUrlV1() {
        String authorizeUrl = feishuProperties.getAuthorizeBaseUrl()
                + feishuProperties.getAuthorizePath()
                + "?app_id=" + feishuProperties.getAppId()
                + "&redirect_uri=" + URLEncoder.encode(feishuProperties.getRedirectUri(), StandardCharsets.UTF_8);
        return ApiResponse.success(authorizeUrl);
    }
}
