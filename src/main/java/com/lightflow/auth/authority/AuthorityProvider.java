package com.lightflow.auth.authority;

/**
 * 权限源:把"用户唯一标识(unionId)"解析成"角色等级 + 权限码"。
 *
 * 这是库的核心可插拔扩展点之一——替代 LightFlow 里写死的"查 lf_user_role 表"逻辑。
 * 使用方按自己的权限模型实现一个 Spring Bean 即可,例如:
 *   - 查自己的用户角色表
 *   - 调统一权限中心
 *   - 读配置白名单
 *
 * 不实现(容器里没有此 Bean)时:JwtAuthenticationFilter 退化为"信任 token 内已签发的权限",
 * 即登录时签进 token 的角色/权限,请求期间不再实时刷新。
 *
 * 与之配套的另一个扩展点是身份源(登录时"凭证→用户"的转换),见后续 UserProfileProvider。
 */
public interface AuthorityProvider {

    /**
     * 按 unionId 解析当前权限。
     * 在每个带 token 的请求里被 JwtAuthenticationFilter 调用以"实时刷新"权限,
     * 所以实现应尽量轻量(必要时自行加缓存)。
     */
    AuthorityResolution resolveByUnionId(String unionId);
}
