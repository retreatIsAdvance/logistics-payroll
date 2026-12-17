package com.company.payroll.domain.payslip;

import java.math.BigDecimal;
import java.util.List;

/**
 * 工资单组织小计：个人工资单下按组织（分拨/车队）汇总的薪资项与应发/扣减/实发。
 */
public record OrganizationSubtotal(String organizationId, List<PayslipItem> items,
                                   BigDecimal gross, BigDecimal deductions, BigDecimal net) {
}
