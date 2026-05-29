package com.lightflow.auth.user;

/**
 * 系统内的「权威用户主体」——登录成功后真正用来签发 token 的用户身份。
 *
 * 这是库与「使用方用户体系」之间的中立载体:{@link UserProfileProvider} 把 unionId(+飞书资料)
 * 解析成 AppUser,AuthService 再用它签 JWT。库本身不关心用户存在哪张表、有哪些业务字段,
 * 只要这几项最小身份信息。
 *
 * - userId:系统内用户主键(没有就给 0)
 * - userName:登录名/账号(LightFlow 里习惯用工号)
 * - nickName:展示名(中文姓名)
 * - unionId:飞书用户唯一标识,贯穿权限解析
 * - avatar:头像地址
 * - employeeNo:工号(可空)
 */
public record AppUser(
        Long userId,
        String userName,
        String nickName,
        String unionId,
        String avatar,
        String employeeNo) {
}
