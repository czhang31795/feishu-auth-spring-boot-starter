package com.lightflow.auth.feishu;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

class RestFeishuAuthClientTest {

    @Test
    void exchangesCodeWithOAuthV2AndReadsTopLevelAccessToken() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        FeishuProperties properties = testProperties();
        RestFeishuAuthClient client = new RestFeishuAuthClient(restTemplate, properties);

        server.expect(requestTo("https://open.feishu.cn/open-apis/authen/v2/oauth/token"))
                .andExpect(method(POST))
                .andExpect(content().json("""
                        {
                          "grant_type": "authorization_code",
                          "client_id": "cli_test",
                          "client_secret": "secret",
                          "code": "auth-code",
                          "redirect_uri": "http://127.0.0.1:5173/auth/feishu/callback"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "code": 0,
                          "msg": "success",
                          "access_token": "user-token"
                        }
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://open.feishu.cn/open-apis/authen/v1/user_info"))
                .andExpect(method(GET))
                .andExpect(header(AUTHORIZATION, "Bearer user-token"))
                .andRespond(withSuccess("""
                        {
                          "code": 0,
                          "data": {
                            "union_id": "ou_42",
                            "name": "Li Si",
                            "avatar_url": "https://example.com/avatar.png",
                            "employee_no": "E0042"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        FeishuUserProfile profile = client.fetchUserProfile("auth-code");

        assertThat(profile.unionId()).isEqualTo("ou_42");
        assertThat(profile.name()).isEqualTo("Li Si");
        assertThat(profile.avatar()).isEqualTo("https://example.com/avatar.png");
        assertThat(profile.employeeNo()).isEqualTo("E0042");
        server.verify();
    }

    @Test
    void acceptsNestedDataAccessTokenForCompatibility() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        RestFeishuAuthClient client = new RestFeishuAuthClient(restTemplate, testProperties());

        server.expect(requestTo("https://open.feishu.cn/open-apis/authen/v2/oauth/token"))
                .andRespond(withSuccess("""
                        {
                          "code": 0,
                          "data": {
                            "access_token": "nested-token"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://open.feishu.cn/open-apis/authen/v1/user_info"))
                .andExpect(header(AUTHORIZATION, "Bearer nested-token"))
                .andRespond(withSuccess("""
                        {
                          "code": 0,
                          "data": {
                            "union_id": "ou_nested"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        FeishuUserProfile profile = client.fetchUserProfile("auth-code");

        assertThat(profile.unionId()).isEqualTo("ou_nested");
        server.verify();
    }

    @Test
    void exposesFeishuErrorDetailsWithoutAppSecret() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        RestFeishuAuthClient client = new RestFeishuAuthClient(restTemplate, testProperties());

        server.expect(requestTo("https://open.feishu.cn/open-apis/authen/v2/oauth/token"))
                .andRespond(withSuccess("""
                        {
                          "code": 20029,
                          "msg": "redirect_uri mismatch"
                        }
                        """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.fetchUserProfile("bad-code"))
                .isInstanceOf(FeishuAuthException.class)
                .hasMessageContaining("20029")
                .hasMessageContaining("redirect_uri mismatch")
                .hasMessageNotContaining("secret");
        server.verify();
    }

    private FeishuProperties testProperties() {
        FeishuProperties properties = new FeishuProperties();
        properties.setAppId("cli_test");
        properties.setAppSecret("secret");
        properties.setRedirectUri("http://127.0.0.1:5173/auth/feishu/callback");
        return properties;
    }
}
