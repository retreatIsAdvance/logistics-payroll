package com.company.payroll.application.tax;

import com.company.payroll.domain.tax.TaxSocial;

import java.math.BigDecimal;

public record TaxSocialResponse(BigDecimal tax, BigDecimal social) {

    public static TaxSocialResponse from(TaxSocial value) {
        return new TaxSocialResponse(value.tax(), value.social());
    }
}
