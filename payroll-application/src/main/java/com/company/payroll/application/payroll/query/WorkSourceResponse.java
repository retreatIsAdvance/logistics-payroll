package com.company.payroll.application.payroll.query;

import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.Ownership;
import com.company.payroll.domain.work.WorkRecord;

import java.math.BigDecimal;
import java.time.LocalDate;

public record WorkSourceResponse(IdempotencyKey key, String organizationId, Ownership ownership, String process,
                                 BigDecimal quantity, String unit, LocalDate workDate, Shift shift, String cargoType,
                                 FactStatus status, String reversalOf, String correctionReason) {

    public static WorkSourceResponse from(WorkRecord w) {
        return new WorkSourceResponse(w.key(), w.organizationId(), w.ownership(), w.process(), w.quantity(),
                w.unit(), w.workDate(), w.shift(), w.cargoType(), w.status(), w.reversalOf(), w.correctionReason());
    }
}
