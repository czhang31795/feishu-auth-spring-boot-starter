package com.lightflow.auth.user;

import java.util.Map;

/**
 * 用户附加属性源:把「用户唯一标识(unionId)」解析成一组业务无关的附加属性,
 * {@code getFsInfo} 会把它们原样放进 {@code UserInfoResponse.attributes} 下发给前端(用于 UI 门控等)。
 *
 * 这是一个<b>可选</b>扩展点(容器里没有此 Bean 时,attributes 为 null,完全向后兼容)。
 * 语义对标 {@code AuthorityProvider}:在 getFsInfo 时按 unionId 实时解析,实现应尽量轻量。
 *
 * 典型用法:使用方查自己的用户表,返回 {@code {"pkDept": 科室, "departmentCn": 科室中文名}} 之类。
 * 库本身不约定具体 key——放什么、前端怎么用,完全由使用方决定。
 */
public interface UserAttributeProvider {

    /**
     * 按 unionId 解析附加属性。
     *
     * @param unionId 飞书用户唯一标识(已非空)
     * @return 附加属性 Map;无可返回时返回空 Map(不要返回 null)
     */
    Map<String, Object> attributesByUnionId(String unionId);
}
