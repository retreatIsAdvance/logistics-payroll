package com.company.payroll.domain.scheme.item;

/**
 * 固定额与外部传入薪资项的归属方式：按计薪主体跨组织事实天数拆分、全额归主组织或全额归方案指定组织。
 */
public enum AttributionMode {
    BY_DAYS,
    PRIMARY_ORGANIZATION,
    SPECIFIED_ORGANIZATION
}
