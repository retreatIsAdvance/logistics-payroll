package com.company.payroll.domain.payrollrun.event;

import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：算薪批次已完成。
 * 携带业务信息：runId, version, detailCount, payslipCount, exceptionCount。
 */
public record PayrollRunCompleted(Instant occurredAt, String runId, int version, int detailCount, int payslipCount, int exceptionCount) implements DomainEvent {
}
