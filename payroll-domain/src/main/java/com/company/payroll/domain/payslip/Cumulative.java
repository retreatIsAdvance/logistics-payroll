package com.company.payroll.domain.payslip;

import java.math.BigDecimal;

/**
 * 累计值对象：某计薪主体的应发、扣款与实发汇总。
 */
public record Cumulative(String payeeId, BigDecimal gross, BigDecimal deductions, BigDecimal net) {
}
