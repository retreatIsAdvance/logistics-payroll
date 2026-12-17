package com.company.payroll.domain.payslip;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.exception.ExceptionType;
import java.math.BigDecimal;
import java.util.List;

/**
 * 工资单聚合根：汇总某计薪主体某周期的薪资项明细与应发/扣款/实发；仅草稿可确认，存在未处理异常时为异常状态。
 */
public record Payslip(String id, String payeeId, Period period, String runId, int runVersion,
                      List<PayslipItem> items, BigDecimal gross, BigDecimal deductions, BigDecimal net,
                      List<OrganizationSubtotal> organizationSubtotals, PayslipStatus status) {

    /** 兼容旧构造：无组织小计。 */
    public Payslip(String id, String payeeId, Period period, String runId, int runVersion,
                   List<PayslipItem> items, BigDecimal gross, BigDecimal deductions, BigDecimal net,
                   PayslipStatus status) {
        this(id, payeeId, period, runId, runVersion, items, gross, deductions, net, List.of(), status);
    }

    public Payslip {
        items = items == null ? List.of() : List.copyOf(items);
        organizationSubtotals = organizationSubtotals == null ? List.of() : List.copyOf(organizationSubtotals);
    }

    /** 确认工资单：仅草稿可确认，确认后进入锁定保护。 */
    public Payslip confirm() {
        if (status != PayslipStatus.DRAFT) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "仅草稿工资单可确认，当前状态: " + status);
        }
        return new Payslip(id, payeeId, period, runId, runVersion, items, gross, deductions, net, organizationSubtotals, PayslipStatus.CONFIRMED);
    }

    /** 把已确认工资单复制到新批次版本（保持确认状态与金额）。 */
    public Payslip copyForRun(String newRunId, int newRunVersion) {
        return new Payslip(java.util.UUID.randomUUID().toString(), payeeId, period, newRunId, newRunVersion,
                items, gross, deductions, net, organizationSubtotals, status);
    }
}
