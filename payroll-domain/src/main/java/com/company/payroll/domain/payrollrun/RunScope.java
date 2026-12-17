package com.company.payroll.domain.payrollrun;

import java.util.List;

/**
 * 跑批范围值对象：按项目点与方案过滤；列表为空表示不限制。
 */
public record RunScope(List<String> organizationIds, List<String> schemeIds) {

    /** 全量跑批范围：不限定项目点与方案。 */
    public static RunScope all() {
        return new RunScope(List.of(), List.of());
    }

    /** 判断项目点是否在跑批范围内（未限定时包含全部）。 */
    public boolean includesOrganization(String organizationId) {
        return organizationIds.isEmpty() || organizationIds.contains(organizationId);
    }

    /** 判断方案是否在跑批范围内（未限定时包含全部）。 */
    public boolean includesScheme(String schemeId) {
        return schemeIds.isEmpty() || schemeIds.contains(schemeId);
    }
}
