package com.company.payroll.domain.payrollrun.event;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：算薪批次已开始。
 * 携带业务信息：runId, period, version, scope。
 */
public record PayrollRunStarted(Instant occurredAt, String runId, Period period, int version, RunScope scope) implements DomainEvent {
}
