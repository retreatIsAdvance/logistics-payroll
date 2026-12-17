package com.company.payroll.domain.tax;

import java.math.BigDecimal;

/**
 * 税费与社保值对象：外部手工录入的税额与社保额。
 */
public record TaxSocial(BigDecimal tax, BigDecimal social) {

    /** 零税费与零社保的默认外部传入值。 */
    public static TaxSocial zero() {
        return new TaxSocial(BigDecimal.ZERO, BigDecimal.ZERO);
    }
}
