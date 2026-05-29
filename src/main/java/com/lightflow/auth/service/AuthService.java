package com.lightflow.auth.service;

import com.lightflow.auth.web.UserInfoResponse;

/**
 * 认证服务:把所有「登录相关」业务聚合在一起,让 Controller 保持很薄。
 *
 * - 飞书 code 登录
 * - 当前登录用户信息查询
 * - 按 unionId 切号(开发联调 / 超管使用)
 */
public interface AuthService {

    /** 飞书授权码登录,成功后返回 JWT token。 */
    String fsLogin(String code);

    /** 读取当前登录用户信息(供前端做 UI 门控)。 */
    UserInfoResponse getFsInfo();

    /** 按 unionId 直接签发该用户的 JWT token(准入由 Controller 把关)。 */
    String devSwitchUserByUnionId(String unionId);
}
