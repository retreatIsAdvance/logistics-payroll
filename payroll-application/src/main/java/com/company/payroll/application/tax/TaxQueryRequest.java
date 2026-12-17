package com.company.payroll.application.tax;

import com.company.payroll.domain.common.Period;

public record TaxQueryRequest(String payeeId, Period period) {

    public static TaxQueryRequest of(String payeeId, Period period) {
        return new TaxQueryRequest(payeeId, period);
    }
}
