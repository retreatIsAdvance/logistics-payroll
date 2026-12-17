package com.company.payroll.application.payroll.query;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.payslip.OrganizationSubtotal;
import com.company.payroll.domain.payslip.PayslipItem;
import com.company.payroll.domain.payslip.PayslipStatus;

import java.math.BigDecimal;
import java.util.List;

public record PayslipResponse(String id, String payeeId, Period period, String runId, int runVersion,
                              List<PayslipItem> items, BigDecimal gross, BigDecimal deductions, BigDecimal net,
                              List<OrganizationSubtotal> organizationSubtotals, PayslipStatus status) {

    public static PayslipResponse from(Payslip p) {
        return new PayslipResponse(p.id(), p.payeeId(), p.period(), p.runId(), p.runVersion(), p.items(),
                p.gross(), p.deductions(), p.net(), p.organizationSubtotals(), p.status());
    }
}
