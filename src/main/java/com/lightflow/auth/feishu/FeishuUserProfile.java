package com.lightflow.auth.feishu;

/**
 * 飞书登录成功后,当前用户的最小身份信息(飞书侧原始数据)。
 *
 * - unionId:飞书用户唯一标识,贯穿后续权限解析与用户主体查询
 * - name:中文姓名,展示用
 * - avatar:头像地址
 * - employeeNo:工号,通常可当系统账号用户名
 */
public record FeishuUserProfile(String unionId, String name, String avatar, String employeeNo) {
}
