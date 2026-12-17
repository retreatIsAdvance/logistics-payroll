package com.company.payroll.domain.payslip.event;

import com.company.payroll.domain.common.Period;
import java.math.BigDecimal;
import com.company.payroll.domain.event.DomainEvent;
import java.time.Instant;

/**
 * 领域事件：工资单已确认。
 * 携带业务信息：payslipId, payeeId, period, net。
 */
public record PayslipConfirmed(Instant occurredAt, String payslipId, String payeeId, Period period, BigDecimal net) implements DomainEvent {
}
