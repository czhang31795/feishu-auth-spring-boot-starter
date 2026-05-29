package com.lightflow.auth.user;

import com.lightflow.auth.feishu.FeishuUserProfile;

/**
 * 身份源:把「飞书 unionId(+登录时拿到的飞书资料)」解析成系统内的权威用户主体 {@link AppUser}。
 *
 * 这是库的核心可插拔扩展点之一——替代 LightFlow 里写死的「查 hreader.user_info 校验用户」逻辑。
 * 使用方按自己的用户体系实现一个 Spring Bean 即可,例如:
 *   - 查自己的用户表(按 unionId),顺便校验在职状态
 *   - 调统一用户中心
 *
 * 不实现(容器里没有此 Bean)时:库提供 {@link DefaultUserProfileProvider} 兜底——
 * 直接信任飞书返回的资料,开箱即用(适合还没接自己用户表的系统先跑起来)。
 *
 * 与之配套的另一个扩展点是权限源(unionId→角色/权限),见 {@code AuthorityProvider}。
 */
public interface UserProfileProvider {

    /**
     * 解析权威用户主体。
     *
     * @param unionId       飞书用户唯一标识(已非空)
     * @param feishuProfile 登录链路里刚从飞书换到的资料;
     *                      非登录链路(如 devSwitch 按 unionId 切号)时为 {@code null}
     * @return 权威用户主体;返回 {@code null} 表示该用户不允许登录(未登记/已离职等),
     *         上层会据此拒绝
     */
    AppUser resolve(String unionId, FeishuUserProfile feishuProfile);
}
