package com.company.payroll.application.scheme.query.scheme;

import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.scheme.item.ProcessFilter;

public record ProcessFilterResponse(String process, String unit, Shift shift) {

    public static ProcessFilterResponse from(ProcessFilter f) {
        return f == null ? null : new ProcessFilterResponse(f.process(), f.unit(), f.shift());
    }

    public ProcessFilter toDomain() {
        return new ProcessFilter(process, unit, shift);
    }
}
