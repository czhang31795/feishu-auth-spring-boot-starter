package com.lightflow.auth.autoconfigure;

import com.lightflow.auth.feishu.FeishuAuthClient;
import com.lightflow.auth.jwt.JwtUtils;
import com.lightflow.auth.security.CurrentUserAccessor;
import com.lightflow.auth.security.JwtAuthenticationFilter;
import com.lightflow.auth.service.AuthService;
import com.lightflow.auth.user.UserProfileProvider;
import com.lightflow.auth.web.AuthExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class AuthAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(AuthAutoConfiguration.class))
            .withPropertyValues(
                    "app.auth.jwt.secret=0123456789012345678901234567890123456789",
                    "app.auth.feishu.app-id=cli_test",
                    "app.auth.feishu.app-secret=test-secret");

    private final WebApplicationContextRunner webContextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(AuthAutoConfiguration.class))
            .withPropertyValues(
                    "app.auth.jwt.secret=0123456789012345678901234567890123456789",
                    "app.auth.feishu.app-id=cli_test",
                    "app.auth.feishu.app-secret=test-secret");

    @Test
    void registersCoreAuthenticationBeans() {
        contextRunner.run(context -> assertThat(context)
                .hasSingleBean(JwtUtils.class)
                .hasSingleBean(CurrentUserAccessor.class)
                .hasSingleBean(JwtAuthenticationFilter.class)
                .hasSingleBean(FeishuAuthClient.class)
                .hasSingleBean(UserProfileProvider.class)
                .hasSingleBean(AuthService.class));
    }

    @Test
    void registersWebAuthenticationBeansInWebApplications() {
        webContextRunner.run(context -> assertThat(context)
                .hasSingleBean(AuthExceptionHandler.class));
    }
}
