package com.company.payroll.domain.payslip;


import com.company.payroll.domain.scheme.item.ItemCategory;
import java.math.BigDecimal;

/**
 * 工资单薪资项行：薪资项名称、类别（收入/扣款）与金额。
 */
public record PayslipItem(String payItemId, String name, ItemCategory category, BigDecimal amount) {
}
