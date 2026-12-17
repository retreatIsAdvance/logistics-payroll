package com.company.payroll.application.scheme.query.price;

import com.company.payroll.domain.price.PriceVersion;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PriceVersionResponse(String versionNo, BigDecimal unitPrice, LocalDate effectiveFrom,
                                   LocalDate effectiveTo) {

    public static PriceVersionResponse from(PriceVersion v) {
        return new PriceVersionResponse(v.versionNo(), v.unitPrice(), v.effectiveFrom(), v.effectiveTo());
    }
}
