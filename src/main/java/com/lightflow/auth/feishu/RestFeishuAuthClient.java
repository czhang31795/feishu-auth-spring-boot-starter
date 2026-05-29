package com.lightflow.auth.feishu;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 真实的飞书 HTTP 客户端:把飞书 code 换成用户资料。
 *
 * 链路是两步(贴近飞书接口语义,便于排错):
 *   1. 用 appId/appSecret 取 tenant_access_token
 *   2. 带 tenant_access_token 用 code 换 user access_token,再拉 user_info
 *
 * 由 AuthAutoConfiguration 注册(@ConditionalOnMissingBean),使用方可换自定义实现。
 */
public class RestFeishuAuthClient implements FeishuAuthClient {

    private final RestTemplate restTemplate;
    private final FeishuProperties properties;

    public RestFeishuAuthClient(RestTemplate restTemplate, FeishuProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    @Override
    public FeishuUserProfile fetchUserProfile(String code) {
        String tenantAccessToken = fetchTenantAccessToken();
        String userAccessToken = exchangeCodeForUserAccessToken(code, tenantAccessToken);
        return fetchUserInfo(userAccessToken);
    }

    private String fetchTenantAccessToken() {
        String url = properties.getBaseUrl() + properties.getTenantAccessTokenPath();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("app_id", properties.getAppId());
        body.put("app_secret", properties.getAppSecret());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        JsonNode response = restTemplate.postForObject(url, new HttpEntity<>(body, headers), JsonNode.class);
        if (response == null || response.path("code").asInt(-1) != 0) {
            throw new IllegalStateException("飞书 tenant_access_token 获取失败");
        }
        String tenantAccessToken = response.path("tenant_access_token").asText(null);
        if (tenantAccessToken == null || tenantAccessToken.isBlank()) {
            throw new IllegalStateException("飞书 tenant_access_token 为空");
        }
        return tenantAccessToken;
    }

    private String exchangeCodeForUserAccessToken(String code, String tenantAccessToken) {
        String url = properties.getBaseUrl() + properties.getOidcAccessTokenPath();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("grant_type", "authorization_code");
        body.put("code", code);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(tenantAccessToken);

        JsonNode response = restTemplate.postForObject(url, new HttpEntity<>(body, headers), JsonNode.class);
        if (response == null || response.path("code").asInt(-1) != 0) {
            throw new IllegalStateException("飞书 code 换取 access_token 失败");
        }
        JsonNode data = response.path("data");
        return data.path("access_token").asText(null);
    }

    private FeishuUserProfile fetchUserInfo(String userAccessToken) {
        String url = properties.getBaseUrl() + properties.getUserInfoPath();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(userAccessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        JsonNode response = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class).getBody();
        if (response == null || response.path("code").asInt(-1) != 0) {
            throw new IllegalStateException("飞书 user_info 获取失败");
        }
        JsonNode data = response.path("data");
        return new FeishuUserProfile(
                data.path("union_id").asText(null),
                data.path("name").asText(null),
                data.path("avatar_url").asText(null),
                data.path("employee_no").asText(null)
        );
    }
}
