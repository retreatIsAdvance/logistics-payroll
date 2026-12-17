package com.company.payroll.application.payroll.payslip;

public record ConfirmPayslipRequest(String payslipId) {

    public static ConfirmPayslipRequest of(String payslipId) {
        return new ConfirmPayslipRequest(payslipId);
    }
}
