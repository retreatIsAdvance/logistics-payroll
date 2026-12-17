package com.company.payroll.application.payroll.query;

import com.company.payroll.domain.payslip.Cumulative;

import java.math.BigDecimal;

public record CumulativeResponse(String payeeId, BigDecimal gross, BigDecimal deductions, BigDecimal net) {

    public static CumulativeResponse from(Cumulative c) {
        return new CumulativeResponse(c.payeeId(), c.gross(), c.deductions(), c.net());
    }
}
