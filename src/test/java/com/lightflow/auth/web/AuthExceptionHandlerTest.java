package com.lightflow.auth.web;

import com.lightflow.auth.feishu.FeishuAuthException;
import com.lightflow.auth.security.AuthenticatedUser;
import com.lightflow.auth.security.CurrentUserAccessor;
import com.lightflow.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthExceptionHandlerTest {

    @Test
    void mapsFeishuAuthExceptionToBadGatewayJson() throws Exception {
        AuthController controller = new AuthController(failingAuthService(), mock(Environment.class), noCurrentUserAccessor());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new AuthExceptionHandler())
                .build();

        mockMvc.perform(post("/fsLogin").param("code", "bad-code"))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value(502))
                .andExpect(jsonPath("$.msg").value("飞书登录失败: redirect_uri mismatch"));
    }

    private AuthService failingAuthService() {
        return new AuthService() {
            @Override
            public String fsLogin(String code) {
                throw new FeishuAuthException("飞书登录失败: redirect_uri mismatch");
            }

            @Override
            public UserInfoResponse getFsInfo() {
                throw new IllegalStateException("not needed");
            }

            @Override
            public String devSwitchUserByUnionId(String unionId) {
                throw new IllegalStateException("not needed");
            }
        };
    }

    private CurrentUserAccessor noCurrentUserAccessor() {
        return new CurrentUserAccessor() {
            @Override
            public AuthenticatedUser currentUser() {
                throw new IllegalStateException("not needed");
            }

            @Override
            public Long currentUserId() {
                throw new IllegalStateException("not needed");
            }
        };
    }
}
