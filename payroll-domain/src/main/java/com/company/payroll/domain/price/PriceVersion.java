package com.company.payroll.domain.price;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 单价版本值对象：版本号、单价与生效区间。
 */
public record PriceVersion(String versionNo, BigDecimal unitPrice, LocalDate effectiveFrom, LocalDate effectiveTo) {

    /** 判断单价版本生效区间是否覆盖指定日期。 */
    public boolean covers(LocalDate date) {
        return !date.isBefore(effectiveFrom) && (effectiveTo == null || !date.isAfter(effectiveTo));
    }
}
