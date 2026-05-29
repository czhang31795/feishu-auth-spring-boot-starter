package com.lightflow.auth.user;

import com.lightflow.auth.feishu.FeishuUserProfile;

/**
 * 默认身份源:不接任何用户表,直接信任入参。
 *
 * - 登录链路(feishuProfile 非空):用飞书资料拼出 {@link AppUser},工号/姓名缺失时回退到 unionId。
 * - 非登录链路(feishuProfile 为 null,如按 unionId 切号):只能用 unionId 拼一个最小主体,
 *   方便本地联调;真实系统应自定义 {@link UserProfileProvider} 查自己的用户表。
 *
 * 设计意图:让使用方「加了依赖就能跑通飞书登录」,再按需替换成查自己用户表的实现。
 *
 * 由 AuthAutoConfiguration 以 {@code @ConditionalOnMissingBean} 注册,使用方提供自己的实现即覆盖。
 */
public class DefaultUserProfileProvider implements UserProfileProvider {

    @Override
    public AppUser resolve(String unionId, FeishuUserProfile feishuProfile) {
        if (feishuProfile != null) {
            String userName = firstNonBlank(feishuProfile.employeeNo(), unionId);
            String nickName = firstNonBlank(feishuProfile.name(), userName);
            return new AppUser(0L, userName, nickName, unionId, feishuProfile.avatar(), feishuProfile.employeeNo());
        }
        // 没有飞书资料(切号场景):用 unionId 兜底,够签出一个可用 token。
        return new AppUser(0L, unionId, unionId, unionId, null, null);
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second;
    }
}
