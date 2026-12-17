package com.company.payroll.domain.common;

import java.time.LocalDate;

/**
 * 规则版本值对象：版本号与生效区间 [effectiveFrom, effectiveTo]，用于日期命中判断。
 */
public record RuleVersion(String versionNo, LocalDate effectiveFrom, LocalDate effectiveTo) {

    /** 判断规则版本生效区间是否覆盖指定日期。 */
    public boolean covers(LocalDate date) {
        return !date.isBefore(effectiveFrom) && (effectiveTo == null || !date.isAfter(effectiveTo));
    }
}
