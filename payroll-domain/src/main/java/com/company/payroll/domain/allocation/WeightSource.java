package com.company.payroll.domain.allocation;


import com.company.payroll.domain.scheme.item.QuantitySource;
/**
 * 权重来源值对象：按某类事实（作业或考勤）的工序/单位汇总数量作为分摊权重。
 */
public record WeightSource(QuantitySource sourceType, String process, String unit) {
}
