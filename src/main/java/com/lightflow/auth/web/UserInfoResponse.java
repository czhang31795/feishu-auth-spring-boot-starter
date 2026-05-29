package com.lightflow.auth.web;

import com.lightflow.auth.security.AuthenticatedUser;

/**
 * 当前登录用户信息的对外响应 DTO(库的稳定契约)。
 *
 * 只保留通用、够前端门控用的字段;LightFlow 原 FeishuInfoResponse 里那些纯占位的审计字段
 * (createBy/createTime/remark 等)不属于通用库,需要的话由使用方自己的 DTO 承载。
 *
 * roleLevel:0 普通用户 / 1 管理员 / 2 超管,前端据此做 UI 门控(后端仍独立校验)。
 */
public class UserInfoResponse {

    private Long id;
    private Long userId;
    private String name;
    private String unionId;
    private String avatar;
    private String employeeNo;
    private Boolean isExist;
    private Integer roleLevel;

    /**
     * 用当前登录用户(JWT 过滤器从 token 还原后放进 SecurityContext 的那个)拼响应。
     * token 里已带姓名/头像/工号,getFsInfo 不必再回查身份源即可返回稳定结果。
     */
    public static UserInfoResponse fromCurrentUser(AuthenticatedUser user, Integer roleLevel) {
        UserInfoResponse response = new UserInfoResponse();
        Long uid = user.getUserId();
        response.setId(uid);
        response.setUserId(uid);
        response.setName(user.getNickName());
        response.setUnionId(user.getUnionId());
        response.setAvatar(user.getAvatar());
        response.setEmployeeNo(user.getUserName());
        response.setIsExist(Boolean.TRUE);
        response.setRoleLevel(roleLevel == null ? 0 : roleLevel);
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUnionId() {
        return unionId;
    }

    public void setUnionId(String unionId) {
        this.unionId = unionId;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getEmployeeNo() {
        return employeeNo;
    }

    public void setEmployeeNo(String employeeNo) {
        this.employeeNo = employeeNo;
    }

    public Boolean getIsExist() {
        return isExist;
    }

    public void setIsExist(Boolean isExist) {
        this.isExist = isExist;
    }

    public Integer getRoleLevel() {
        return roleLevel;
    }

    public void setRoleLevel(Integer roleLevel) {
        this.roleLevel = roleLevel;
    }
}
