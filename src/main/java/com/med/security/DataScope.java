package com.med.security;

/**
 * 数据范围（F1-06 的「团队 / 辖区 / 本人」三级授权之一）。
 *
 * <p>角色与范围的对应关系见 {@link DataScopes}；具体查询如何落地由各业务模块负责：
 * <ul>
 *   <li>{@link #ALL} 辖区/全院：不加限制，可按团队、医生作为普通筛选条件</li>
 *   <li>{@link #TEAM} 本团队：列表强制按签约医生所属团队过滤（患者档案），
 *       详情走 {@code AccessService} 的团队内/跨团队授权校验</li>
 *   <li>{@link #SELF} 本人：按责任人字段过滤（如随访任务的 {@code executor_id}、
 *       随访记录的录入人），留给随访执行类资源使用</li>
 *   <li>{@link #NONE} 无数据范围：账号未分配角色或角色未知时使用，返回空结果而不退化为全量</li>
 * </ul>
 */
public enum DataScope {

    ALL("辖区（全部数据）"),
    TEAM("本团队"),
    SELF("本人"),
    NONE("无可见数据");

    private final String label;

    DataScope(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
