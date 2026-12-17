package com.company.payroll.application.payroll.run;

public record RecalculatePayrollRunRequest(String runId) {

    public static RecalculatePayrollRunRequest of(String runId) {
        return new RecalculatePayrollRunRequest(runId);
    }
}
