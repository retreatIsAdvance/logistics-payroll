package com.company.payroll.application.payroll.query;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.domain.payrollrun.RunStatus;

import java.time.Instant;

public record PayrollRunResponse(String id, Period period, RunScope scope, int version, RunStatus status,
                                 Instant createdAt) {

    public static PayrollRunResponse from(PayrollRun run) {
        return new PayrollRunResponse(run.id(), run.period(), run.scope(), run.version(), run.status(), run.createdAt());
    }
}
