# feishu-auth-spring-boot-starter

飞书登录 + JWT + 三角色 RBAC 的可复用 Spring Boot Starter。从 LightFlow 抽出来,给公司内其它
Spring Boot 系统复用同一套「认证 + 鉴权」。

新系统最少只需要做三件事:

1. 通过 GitHub/JitPack 安装这个 starter。
2. 配自己的飞书 `app-id` / `app-secret` / `redirect-uri` 和 JWT 密钥。
3. 在自己的 `SecurityConfig` 里挂上 `JwtAuthenticationFilter`。

用户体系、权限模型用接口暴露成可插拔扩展点。简单内部工具可以先用默认实现直接跑通;生产系统建议实现
`UserProfileProvider` 和 `AuthorityProvider` 接自己的用户表与角色表。

## 发布到 GitHub

推荐把本目录作为独立 GitHub 仓库发布,仓库名建议:

```text
feishu-auth-spring-boot-starter
```

JitPack 要求仓库根目录能直接构建 Maven 项目,所以不要把整个 LightFlow 大仓直接丢给 JitPack。最佳做法是:

```bash
git remote set-url origin https://github.com/czhang31795/feishu-auth-spring-boot-starter.git
git push -u origin HEAD
git tag v0.2.0
git push origin v0.2.0
```

如果 GitHub owner 不是 `czhang31795`,同步改一下 `pom.xml` 里的 `url` / `scm` 元信息即可。依赖坐标以
JitPack 生成的 GitHub 坐标为准。

## 新系统安装

在新系统的 `pom.xml` 加 JitPack 仓库:

```xml
<repositories>
  <repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
  </repository>
</repositories>
```

再加依赖:

```xml
<dependency>
  <groupId>com.github.czhang31795</groupId>
  <artifactId>feishu-auth-spring-boot-starter</artifactId>
  <version>v0.2.0</version>
</dependency>
```

如果包是私有仓库,也可以用 GitHub Packages,但 Maven 拉取通常需要配置 PAT。公开 GitHub 仓库 + JitPack
是目前最省心的安装方式。

## 新系统配置

`application.yml`:

```yaml
app:
  auth:
    jwt:
      # 生产不要写死在仓库里,建议走环境变量或配置中心。
      secret: ${APP_AUTH_JWT_SECRET}
      expire-minutes: 120
    feishu:
      app-id: ${FEISHU_APP_ID}
      app-secret: ${FEISHU_APP_SECRET}
      # 飞书后台配置的 OAuth 回调地址,必须完整到前端 callback 路由,并和飞书后台完全一致。
      redirect-uri: ${FEISHU_REDIRECT_URI}
```

本 starter 的配置前缀固定为:

- `app.auth.jwt.*`
- `app.auth.feishu.*`

飞书登录默认使用 OAuth v2:

| 配置 | 默认值 | 说明 |
| --- | --- | --- |
| `app.auth.feishu.authorize-base-url` | `https://accounts.feishu.cn/open-apis` | 前端跳转授权页域名 |
| `app.auth.feishu.authorize-path` | `/authen/v1/authorize` | 授权页路径 |
| `app.auth.feishu.base-url` | `https://open.feishu.cn/open-apis` | 服务端 OpenAPI 域名 |
| `app.auth.feishu.oauth-token-path` | `/authen/v2/oauth/token` | code 换 user access token |
| `app.auth.feishu.user-info-path` | `/authen/v1/user_info` | user access token 换用户资料 |

旧的 `tenantAccessTokenPath` / `oidcAccessTokenPath` 配置已经移除;飞书 OAuth v2 登录不再需要先取
`tenant_access_token`。

## SecurityConfig

本 starter 只注册认证相关 Bean,不替业务系统配置 `SecurityFilterChain`。每个系统需要自己决定哪些路径放行,
并把 `JwtAuthenticationFilter` 加到 `UsernamePasswordAuthenticationFilter` 前面。

```java
import com.lightflow.auth.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/fs/**", "/fsLogin", "/dev/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
```

登录链路:

```text
前端请求 /fs/get_authorizeUrl_v1
  -> 跳飞书授权页
  -> 飞书回调带 code
  -> 前端 POST /fsLogin?code=xxx
  -> 后端返回 JWT
  -> 后续请求带 Authorization: Bearer <token>
```

## 自动注册的 Bean

全部默认 Bean 都是 `@ConditionalOnMissingBean`,业务系统注册同类型 Bean 即可覆盖。

| Bean | 作用 |
| --- | --- |
| `JwtUtils` | JWT 签发 / 解析 |
| `CurrentUserAccessor` | 业务层读取当前登录用户 |
| `JwtAuthenticationFilter` | 从请求头取 Bearer token,还原用户到 SecurityContext |
| `FeishuAuthClient` | 飞书 code 换用户资料,默认 `RestFeishuAuthClient` |
| `UserProfileProvider` | unionId 解析成系统用户主体 |
| `AuthService` | 登录编排 |
| `AuthController` / `FeishuAuthorizeController` | 登录 HTTP 入口 |

## HTTP 接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/fs/get_authorizeUrl_v1` | 返回飞书授权地址 |
| POST | `/fsLogin?code=xxx` | 飞书授权码登录,返回 token |
| GET | `/getFsInfo` | 当前登录用户信息 |
| POST | `/dev/switchUserByUnionId` | 按 unionId 切号,dev profile 放行,其它 profile 仅超管 |

## 生产系统扩展点

### `UserProfileProvider`

默认实现会直接信任飞书返回的用户资料。生产系统通常要接自己的用户表,校验用户是否存在、是否在职。

```java
import com.lightflow.auth.feishu.FeishuUserProfile;
import com.lightflow.auth.user.AppUser;
import com.lightflow.auth.user.UserProfileProvider;
import org.springframework.stereotype.Component;

@Component
public class MyUserProfileProvider implements UserProfileProvider {

    private final MyUserMapper userMapper;

    public MyUserProfileProvider(MyUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public AppUser resolve(String unionId, FeishuUserProfile feishuProfile) {
        MyUser user = userMapper.selectActiveByUnionId(unionId);
        if (user == null) {
            return null;
        }
        return new AppUser(
                user.getId(),
                user.getEmployeeNo(),
                user.getName(),
                unionId,
                user.getAvatar(),
                user.getEmployeeNo());
    }
}
```

返回 `null` 表示拒绝登录,上层会抛 `AuthenticationFailedException`。

### `AuthorityProvider`

用于把 `unionId` 解析成角色等级与权限码。提供后,JWT 过滤器会在每个请求中实时刷新权限。

```java
import com.lightflow.auth.authority.AuthorityProvider;
import com.lightflow.auth.authority.AuthorityResolution;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;

@Component
public class MyAuthorityProvider implements AuthorityProvider {

    private final MyRoleMapper roleMapper;

    public MyAuthorityProvider(MyRoleMapper roleMapper) {
        this.roleMapper = roleMapper;
    }

    @Override
    public AuthorityResolution resolveByUnionId(String unionId) {
        int roleLevel = roleMapper.maxRoleLevel(unionId);
        Set<String> permissions = new LinkedHashSet<>();
        permissions.add("process:definition:read");
        if (roleLevel >= 1) {
            permissions.add("process:definition:write");
        }
        if (roleLevel >= 2) {
            permissions.add("system:rbac:manage");
        }
        return new AuthorityResolution(roleLevel, permissions);
    }
}
```

默认角色约定:

| `roleLevel` | 自动补充角色 |
| --- | --- |
| `0` | `ROLE_USER` |
| `1` | `ROLE_ADMIN` |
| `>=2` | `ROLE_SUPER_ADMIN` |

### `UserAttributeProvider`

可选扩展点。`/getFsInfo` 会把它返回的 Map 放进 `UserInfoResponse.attributes`,适合给前端做科室、岗位等
UI 门控。

```java
import com.lightflow.auth.user.UserAttributeProvider;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class MyUserAttributeProvider implements UserAttributeProvider {

    @Override
    public Map<String, Object> attributesByUnionId(String unionId) {
        return Map.of("department", "光学室");
    }
}
```

## 业务代码读取当前用户

```java
import com.lightflow.auth.security.AuthenticatedUser;
import com.lightflow.auth.security.CurrentUserAccessor;
import org.springframework.stereotype.Service;

@Service
public class MyService {

    private final CurrentUserAccessor currentUserAccessor;

    public MyService(CurrentUserAccessor currentUserAccessor) {
        this.currentUserAccessor = currentUserAccessor;
    }

    public void doSomething() {
        AuthenticatedUser user = currentUserAccessor.currentUser();
        Long userId = user.getUserId();
        String unionId = user.getUnionId();
    }
}
```

方法级鉴权:

```java
@PreAuthorize("hasRole('SUPER_ADMIN')")
public void manageSystem() {
}
```

## 默认异常处理

本 starter 会给库内 `AuthController` 注册默认异常映射,只作用于登录相关接口,不会抢业务系统其它接口的
`@RestControllerAdvice`:

- 飞书 OpenAPI / 配置问题:HTTP 502,返回 `{code:502,msg:"..."}`
- 用户未登记、飞书资料不完整、切号参数错误:HTTP 401,返回 `{code:401,msg:"..."}`
- 切号无权限:HTTP 403,返回 `{code:403,msg:"当前账号无权限执行该操作"}`

如果业务系统已有自己的返回格式,注册同类型 `AuthExceptionHandler` Bean 或覆盖 `AuthController` 即可替换。
自定义示例:

```java
@ExceptionHandler(AuthenticationFailedException.class)
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public ApiResponse<Void> handleAuthFailed(AuthenticationFailedException ex) {
    return new ApiResponse<>(401, null, ex.getMessage());
}

@ExceptionHandler(AccessDeniedException.class)
@ResponseStatus(HttpStatus.FORBIDDEN)
public ApiResponse<Void> handleAccessDenied(AccessDeniedException ex) {
    return new ApiResponse<>(403, null, "当前账号无权限执行该操作");
}
```

## 发版流程

```bash
mvn test
git status
git add .
git commit -m "release: prepare v0.2.0"
git tag v0.2.0
git push origin HEAD
git push origin v0.2.0
```

然后打开:

```text
https://jitpack.io/#czhang31795/feishu-auth-spring-boot-starter/v0.2.0
```

第一次有新系统拉取依赖时,JitPack 会按 tag 构建并缓存 Jar。

## 安全注意

- 不要把飞书 `app-secret`、数据库密码、JWT `secret` 提交到 GitHub。
- 生产 JWT 密钥建议每个环境独立配置,至少 32 字节。
- 如果旧仓库里已经提交过真实密钥,按泄露处理:轮换飞书应用密钥、数据库密码和 JWT 密钥。
- 私有包如果不用 JitPack 私库,也可以走 GitHub Packages,但 Maven 使用方需要配置 GitHub PAT。
