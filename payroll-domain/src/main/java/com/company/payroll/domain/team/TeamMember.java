package com.company.payroll.domain.team;

import java.time.LocalDate;

/**
 * 班组成员值对象：计薪主体、岗位角色与任职有效期。
 */
public record TeamMember(String payeeId, String role, LocalDate effectiveFrom, LocalDate effectiveTo) {

    /** 判断成员任职有效期是否覆盖指定日期。 */
    public boolean effectiveOn(LocalDate date) {
        return !date.isBefore(effectiveFrom) && (effectiveTo == null || !date.isAfter(effectiveTo));
    }
}
