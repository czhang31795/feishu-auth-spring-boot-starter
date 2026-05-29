# feishu-auth-spring-boot-starter

飞书登录 + JWT + 三角色 RBAC 的可复用 Spring Boot Starter。从 LightFlow 抽出来,给公司内其它
Spring Boot 系统复用同一套「认证 + 鉴权」。

加上依赖、配好飞书 appId/secret、在自己的 `SecurityConfig` 里挂一个过滤器,就能跑通飞书登录。
用户体系、权限模型用接口暴露成可插拔扩展点,各系统按需替换。

- groupId / artifactId:`com.xy` / `feishu-auth-spring-boot-starter`
- 包名:`com.lightflow.auth.*`
- 配置前缀:`app.auth.*`(JWT 在 `app.auth.jwt`,飞书在 `app.auth.feishu`)

---

## 一、提供了什么

**自动注册的 Bean(全部 `@ConditionalOnMissingBean`,给同类型 Bean 即覆盖):**

| Bean | 作用 |
| --- | --- |
| `JwtUtils` | JWT 签发 / 解析 |
| `CurrentUserAccessor` | 业务层读「当前登录用户」,不直接碰 SecurityContext |
| `JwtAuthenticationFilter` | 从请求头取 Bearer token → 还原用户 → 放进 SecurityContext |
| `FeishuAuthClient` | 飞书 code → 用户资料(默认 `RestFeishuAuthClient`,真实 HTTP) |
| `UserProfileProvider` | unionId → 系统用户主体(默认 `DefaultUserProfileProvider`,信任飞书资料) |
| `AuthService` | 登录编排 |
| `AuthController` / `FeishuAuthorizeController` | 登录相关 HTTP 入口(仅 Web 应用) |

**开箱即用的 HTTP 接口:**

| 方法 | 路径 | 说明 | 返回 |
| --- | --- | --- | --- |
| GET | `/fs/get_authorizeUrl_v1` | 拿飞书授权跳转地址 | `ApiResponse<String>` |
| POST | `/fsLogin?code=xxx` | 飞书授权码登录,返回 token | `FsLoginResponse` |
| GET | `/getFsInfo` | 当前登录用户信息 | `ApiResponse<UserInfoResponse>` |
| POST | `/dev/switchUserByUnionId` | 按 unionId 切号(dev 放行 / 否则仅超管) | `FsLoginResponse` |

> 本 starter **只注册 Bean,不替你配置 `SecurityFilterChain`**——放行哪些路径、过滤器挂载顺序各系统差异
> 太大。你需要在自己的 `SecurityConfig` 里把 `JwtAuthenticationFilter` 加到链上(见下文)。

---

## 二、快速开始

### 1. 加依赖

走 jitpack(git 依赖):

```xml
<repositories>
  <repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
  </repository>
</repositories>

<dependency>
  <groupId>com.github.你的github用户名</groupId>
  <artifactId>feishu-auth-spring-boot-starter</artifactId>
  <version>v0.0.1</version> <!-- git tag 或 commit -->
</dependency>
```

或本地 `mvn install` 后:

```xml
<dependency>
  <groupId>com.xy</groupId>
  <artifactId>feishu-auth-spring-boot-starter</artifactId>
  <version>0.0.1-SNAPSHOT</version>
</dependency>
```

### 2. 配 application.yml

```yaml
app:
  auth:
    jwt:
      secret: 换成足够长的随机串-各环境保持一致-至少32字节   # 生产务必覆盖
      expire-minutes: 120
    feishu:
      app-id: cli_xxxxxxxx
      app-secret: xxxxxxxx
      redirect-uri: https://你的前端域名/   # 飞书后台配的回调地址
```

### 3. 在自己的 SecurityConfig 里挂过滤器(必做)

把库提供的 `JwtAuthenticationFilter` 注入进来,加到 `UsernamePasswordAuthenticationFilter` 之前,
并放行登录相关路径:

```java
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 登录前要能匿名访问的入口
                        .requestMatchers("/fs/**", "/fsLogin", "/dev/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
```

> `JwtAuthenticationFilter` 解析失败(token 非法/过期)时**不会抛异常打断请求**,只是不往
> SecurityContext 放用户;后续 `anyRequest().authenticated()` 会拒掉,由你的
> `AuthenticationEntryPoint` 统一返回 401。

这样就跑通了:前端调 `/fs/get_authorizeUrl_v1` 跳飞书 → 回调拿 code → `/fsLogin` 换 token →
之后带 `Authorization: Bearer <token>` 访问业务接口。

---

## 三、配置项参考

### `app.auth.jwt.*`

| 键 | 默认值 | 说明 |
| --- | --- | --- |
| `secret` | (中性占位串) | HMAC 密钥,**生产务必覆盖**,各环境一致 |
| `header-name` | `Authorization` | token 所在请求头 |
| `token-prefix` | `Bearer` | token 前缀 |
| `issuer` | `feishu-auth-starter` | 签发者,排查用 |
| `expire-minutes` | `120` | token 有效期(分钟) |

### `app.auth.feishu.*`

| 键 | 默认值 | 说明 |
| --- | --- | --- |
| `app-id` / `app-secret` | `replace-me` | 飞书自建应用凭证 |
| `redirect-uri` | `http://127.0.0.1:5173` | OAuth 回调地址 |
| `base-url` | `https://open.feishu.cn/open-apis` | 飞书开放平台前缀 |
| `authorize-path` | `/authen/v1/index` | 授权页路径 |
| `tenant-access-token-path` | `/auth/v3/tenant_access_token/internal` | 取 tenant_access_token |
| `oidc-access-token-path` | `/authen/v1/oidc/access_token` | code 换 user access_token |
| `user-info-path` | `/authen/v1/user_info` | 拉用户资料 |

---

## 四、三个扩展点

库把「与具体系统耦合的三件事」抽成了接口。不提供时各有默认实现,能跑通最简飞书登录;
要接自己的用户/权限体系时,注册同类型 Bean 覆盖即可。

### 1. `AuthorityProvider`(权限源,最常替换)

`unionId → 角色等级 + 权限码`。**不提供时**:`JwtAuthenticationFilter` 信任 token 内签发时的权限,
登录按普通用户(roleLevel=0)签发。提供后,每个请求会用它实时刷新权限(改了角色不必等 token 过期)。

```java
@Component
public class MyAuthorityProvider implements AuthorityProvider {

    private final MyRoleMapper roleMapper; // 你自己的角色表

    public MyAuthorityProvider(MyRoleMapper roleMapper) {
        this.roleMapper = roleMapper;
    }

    @Override
    public AuthorityResolution resolveByUnionId(String unionId) {
        int roleLevel = roleMapper.maxRoleLevel(unionId); // 0 普通 / 1 管理员 / 2 超管
        Set<String> permissions = new LinkedHashSet<>();
        permissions.add("process:definition:read");
        if (roleLevel >= 1) permissions.add("process:definition:write");
        if (roleLevel >= 2) permissions.add("system:rbac:manage");
        return new AuthorityResolution(roleLevel, permissions);
    }
}
```

> 这个接口会在**每个带 token 的请求**里被调用,实现请尽量轻量(必要时自己加缓存)。
> roleLevel 与默认角色的约定:`>=2 → ROLE_SUPER_ADMIN`,`==1 → ROLE_ADMIN`,其它 `ROLE_USER`
> (由 `AuthenticatedUser.of` 自动补)。

### 2. `UserProfileProvider`(身份源)

`unionId(+登录时的飞书资料) → 系统用户主体 AppUser`。**默认实现**直接信任飞书返回的资料(开箱即用);
要校验「用户是否登记/在职」或返回系统内 userId,就实现自己的:

```java
@Component
public class MyUserProfileProvider implements UserProfileProvider {

    private final MyUserMapper userMapper;

    public MyUserProfileProvider(MyUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public AppUser resolve(String unionId, FeishuUserProfile feishuProfile) {
        MyUser u = userMapper.selectActiveByUnionId(unionId);
        if (u == null) {
            return null; // 返回 null → 上层抛「用户未登记或已离职」拒绝登录
        }
        return new AppUser(u.getId(), u.getEmployeeNo(), u.getName(), unionId, u.getAvatar(), u.getEmployeeNo());
    }
}
```

> `feishuProfile` 在飞书登录链路里非空;按 unionId 切号(`/dev/switchUserByUnionId`)时为 null。

### 3. `FeishuAuthClient`(飞书调用,一般不用换)

`code → FeishuUserProfile`。默认 `RestFeishuAuthClient` 走标准两步(tenant_access_token →
code 换 user access_token → user_info)。只有对接特殊飞书链路时才需要自定义。

---

## 五、读取当前登录用户

业务代码注入 `CurrentUserAccessor`,不要直接碰 `SecurityContextHolder`:

```java
@Service
public class MyService {

    private final CurrentUserAccessor currentUser;

    public MyService(CurrentUserAccessor currentUser) {
        this.currentUser = currentUser;
    }

    public void doSomething() {
        Long uid = currentUser.currentUserId();
        AuthenticatedUser u = currentUser.currentUser(); // 无已认证用户时抛 IllegalStateException
        String unionId = u.getUnionId();
        Integer roleLevel = u.getUserType();
    }
}
```

方法级鉴权可直接用 Spring Security 注解(配合 `@EnableMethodSecurity`):

```java
@PreAuthorize("hasRole('SUPER_ADMIN')")
public void manageRbac() { ... }
```

---

## 六、异常处理建议

- 登录/身份校验失败抛 `com.lightflow.auth.exception.AuthenticationFailedException`(运行时异常)。
- 切号准入不足抛 Spring Security 的 `AccessDeniedException`。

库**不注册**全局异常处理器(避免和你已有的 `@RestControllerAdvice` 冲突)。建议在你的全局处理器里
把 `AuthenticationFailedException` 映射成 401、把 `AccessDeniedException` 映射成 403,返回你系统统一的
JSON 壳。

---

## 七、开箱即用 vs 接生产用户体系

| 场景 | 你要做的 |
| --- | --- |
| 先跑通飞书登录(demo / 内部工具) | 只配 `app.auth.feishu.*` + `app.auth.jwt.secret`,挂好过滤器。用默认 `UserProfileProvider`(信任飞书)、不提供 `AuthorityProvider`(全员普通用户) |
| 接自己的用户表 + 权限模型 | 额外实现 `UserProfileProvider`(校验/补 userId)和 `AuthorityProvider`(解析角色权限) |
