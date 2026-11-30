package com.lightflow.auth.web;

import com.lightflow.auth.feishu.FeishuProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FeishuAuthorizeControllerTest {

    @Test
    void buildsAuthorizeUrlFromAccountsDomainAndFullCallbackPath() {
        FeishuProperties properties = new FeishuProperties();
        properties.setAppId("cli_test");
        properties.setRedirectUri("http://127.0.0.1:5173/auth/feishu/callback");
        FeishuAuthorizeController controller = new FeishuAuthorizeController(objectProvider(properties));

        ApiResponse<String> response = controller.getAuthorizeUrlV1();

        assertThat(response.code()).isEqualTo(200);
        assertThat(response.data())
                .startsWith("https://accounts.feishu.cn/open-apis/authen/v1/authorize?app_id=cli_test")
                .contains("redirect_uri=http%3A%2F%2F127.0.0.1%3A5173%2Fauth%2Ffeishu%2Fcallback");
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<FeishuProperties> objectProvider(FeishuProperties properties) {
        ObjectProvider<FeishuProperties> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(properties);
        return provider;
    }
}
