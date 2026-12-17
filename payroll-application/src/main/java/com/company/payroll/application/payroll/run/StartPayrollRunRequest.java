package com.company.payroll.application.payroll.run;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.payrollrun.RunScope;

public record StartPayrollRunRequest(Period period, RunScope scope) {

    public static StartPayrollRunRequest of(Period period, RunScope scope) {
        return new StartPayrollRunRequest(period, scope);
    }
}
