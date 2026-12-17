package com.company.payroll.domain.payslip.event;

import com.company.payroll.domain.common.Period;
import java.math.BigDecimal;
import com.company.payroll.domain.payslip.PayslipStatus;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：工资单已生成。
 * 携带业务信息：payslipId, payeeId, period, runId, runVersion, net, status。
 */
public record PayslipGenerated(Instant occurredAt, String payslipId, String payeeId, Period period, String runId, int runVersion, BigDecimal net, PayslipStatus status) implements DomainEvent {
}
