package com.company.payroll.application.tax;

import com.company.payroll.domain.common.Period;

import java.math.BigDecimal;

public record TaxEntryRequest(String payeeId, Period period, BigDecimal tax, BigDecimal social) {

    public static TaxEntryRequest of(String payeeId, Period period, BigDecimal tax, BigDecimal social) {
        return new TaxEntryRequest(payeeId, period, tax, social);
    }
}
