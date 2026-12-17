package com.company.payroll.application.scheme.query.allocation;

import com.company.payroll.domain.allocation.WeightSource;
import com.company.payroll.domain.scheme.item.QuantitySource;

public record WeightSourceResponse(QuantitySource sourceType, String process, String unit) {

    public static WeightSourceResponse from(WeightSource w) {
        return w == null ? null : new WeightSourceResponse(w.sourceType(), w.process(), w.unit());
    }

    public WeightSource toDomain() {
        return new WeightSource(sourceType, process, unit);
    }
}
