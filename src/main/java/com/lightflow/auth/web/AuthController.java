package com.lightflow.auth.web;

import com.lightflow.auth.security.AuthenticatedUser;
import com.lightflow.auth.security.CurrentUserAccessor;
import com.lightflow.auth.service.AuthService;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 认证相关 HTTP 入口,刻意保持很薄——真正逻辑在 {@link AuthService}。
 *
 * 路径沿用 LightFlow 旧约定(/fsLogin、/getFsInfo、/dev/switchUserByUnionId),
 * 让现有前端登录调用点零改动。本类由 AuthAutoConfiguration 以 @Bean 注册(库不被组件扫描),
 * 使用方提供同类型 Bean 即可覆盖。
 */
@RestController
public class AuthController {

    private final AuthService authService;
    private final Environment environment;
    private final CurrentUserAccessor currentUserAccessor;

    public AuthController(AuthService authService,
                          Environment environment,
                          CurrentUserAccessor currentUserAccessor) {
        this.authService = authService;
        this.environment = environment;
        this.currentUserAccessor = currentUserAccessor;
    }

    @PostMapping("/fsLogin")
    public FsLoginResponse fsLogin(@RequestParam("code") String code) {
        return FsLoginResponse.success(authService.fsLogin(code));
    }

    @GetMapping("/getFsInfo")
    public ApiResponse<UserInfoResponse> getFsInfo() {
        return ApiResponse.success(authService.getFsInfo());
    }

    /**
     * 按 unionId 切换登录身份,签发对应用户的 token。
     *
     * 准入:
     *   - 开发 profile(dev):放行(保留本地联调能力)
     *   - 其它 profile:只放超级管理员(userType >= 2)
     *
     * 路径保留 /dev/switchUserByUnionId 不破坏前端已有调用;即便 SecurityConfig 把 /dev/**
     * 放行也没问题——本方法自己做权限判断,未登录或角色不够都会被拒。
     */
    @PostMapping("/dev/switchUserByUnionId")
    public FsLoginResponse devSwitchUserByUnionId(@RequestBody(required = false) Map<String, String> body) {
        boolean isDevProfile = environment.acceptsProfiles(Profiles.of("dev"));
        if (!isDevProfile && !isCurrentUserSuperAdmin()) {
            throw new AccessDeniedException("仅超级管理员或开发环境允许切换账号");
        }
        String unionId = body == null ? null : body.get("unionId");
        FsLoginResponse response = FsLoginResponse.success(authService.devSwitchUserByUnionId(unionId));
        response.setMsg("切换成功");
        return response;
    }

    /** userType >= 2 即超级管理员;未登录 / 拿不到用户返回 false。 */
    private boolean isCurrentUserSuperAdmin() {
        try {
            AuthenticatedUser user = currentUserAccessor.currentUser();
            Integer ut = user == null ? null : user.getUserType();
            return ut != null && ut >= 2;
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
