package com.lightflow.auth.feishu;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 真实的飞书 HTTP 客户端:把飞书 code 换成用户资料。
 *
 * 链路是两步(贴近飞书接口语义,便于排错):
 *   1. 用 appId/appSecret/code/redirectUri 走 OAuth v2 换 user access_token
 *   2. 带 user access_token 拉 user_info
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
        String userAccessToken = exchangeCodeForUserAccessToken(code);
        return fetchUserInfo(userAccessToken);
    }

    private String exchangeCodeForUserAccessToken(String code) {
        String url = properties.getBaseUrl() + properties.getOauthTokenPath();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("grant_type", "authorization_code");
        body.put("client_id", properties.getAppId());
        body.put("client_secret", properties.getAppSecret());
        body.put("code", code);
        body.put("redirect_uri", properties.getRedirectUri());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        JsonNode response = postForJson(url, new HttpEntity<>(body, headers), "飞书 code 换取 access_token 失败");
        assertFeishuSuccess(response, "飞书 code 换取 access_token 失败");
        String userAccessToken = firstText(response.path("data"), "access_token");
        if (isBlank(userAccessToken)) {
            userAccessToken = firstText(response, "access_token");
        }
        return requireText(userAccessToken, "飞书 access_token 为空");
    }

    private FeishuUserProfile fetchUserInfo(String userAccessToken) {
        String url = properties.getBaseUrl() + properties.getUserInfoPath();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(userAccessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        JsonNode response = exchangeForJson(url, new HttpEntity<>(headers), "飞书 user_info 获取失败");
        assertFeishuSuccess(response, "飞书 user_info 获取失败");
        JsonNode data = response.path("data");
        return new FeishuUserProfile(
                data.path("union_id").asText(null),
                data.path("name").asText(null),
                data.path("avatar_url").asText(null),
                data.path("employee_no").asText(null)
        );
    }

    private JsonNode postForJson(String url, HttpEntity<?> entity, String operation) {
        try {
            return restTemplate.postForObject(url, entity, JsonNode.class);
        } catch (RestClientResponseException ex) {
            throw new FeishuAuthException(operation + ": HTTP " + ex.getStatusCode().value() + " " + ex.getResponseBodyAsString(), ex);
        } catch (RuntimeException ex) {
            throw new FeishuAuthException(operation + ": " + ex.getMessage(), ex);
        }
    }

    private JsonNode exchangeForJson(String url, HttpEntity<?> entity, String operation) {
        try {
            return restTemplate.exchange(url, HttpMethod.GET, entity, JsonNode.class).getBody();
        } catch (RestClientResponseException ex) {
            throw new FeishuAuthException(operation + ": HTTP " + ex.getStatusCode().value() + " " + ex.getResponseBodyAsString(), ex);
        } catch (RuntimeException ex) {
            throw new FeishuAuthException(operation + ": " + ex.getMessage(), ex);
        }
    }

    private void assertFeishuSuccess(JsonNode response, String operation) {
        if (response == null) {
            throw new FeishuAuthException(operation + ": 飞书响应为空");
        }
        if (response.path("code").asInt(-1) != 0) {
            throw new FeishuAuthException(operation + ": " + describeFeishuError(response));
        }
    }

    private String describeFeishuError(JsonNode response) {
        List<String> parts = new ArrayList<>();
        JsonNode code = response.path("code");
        if (!code.isMissingNode() && !code.isNull()) {
            parts.add("code=" + code.asText());
        }
        addIfPresent(parts, response, "msg");
        addIfPresent(parts, response, "message");
        addIfPresent(parts, response, "error_description");
        addIfPresent(parts, response, "error");
        if (parts.isEmpty()) {
            return response.toString();
        }
        return String.join(", ", parts);
    }

    private void addIfPresent(List<String> parts, JsonNode node, String field) {
        String value = firstText(node, field);
        if (!isBlank(value)) {
            parts.add(field + "=" + value);
        }
    }

    private String firstText(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        String value = node.path(field).asText(null);
        return isBlank(value) ? null : value;
    }

    private String requireText(String value, String message) {
        if (isBlank(value)) {
            throw new FeishuAuthException(message);
        }
        return value;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
