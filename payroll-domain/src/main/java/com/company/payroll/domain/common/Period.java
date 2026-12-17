package com.company.payroll.domain.common;

import java.time.LocalDate;

/**
 * 结算周期值对象：支持按天（yyyy-MM-dd）或按月（yyyy-MM），封装起止日期与包含判断。
 */
public record Period(PeriodType type, String value) {

    public Period {
        if (type == PeriodType.MONTH) {
            LocalDate.parse(value + "-01");
        } else {
            LocalDate.parse(value);
        }
    }

    /** 周期起始日期，按周期类型（日/月）推算。 */
    public LocalDate start() {
        return type == PeriodType.MONTH ? LocalDate.parse(value + "-01") : LocalDate.parse(value);
    }

    /** 周期结束日期，按周期类型（日/月）推算。 */
    public LocalDate end() {
        return type == PeriodType.MONTH ? start().withDayOfMonth(start().lengthOfMonth()) : start();
    }

    /** 判断日期是否落在本周期内。 */
    public boolean contains(LocalDate date) {
        return !date.isBefore(start()) && !date.isAfter(end());
    }
}
