package com.company.payroll.domain.tax;

import com.company.payroll.domain.common.Period;

import java.math.BigDecimal;

/**
 * 税费社保录入端口：按计薪主体与周期读取/录入外部税费数据。
 */
public interface TaxSocialInputPort {
    TaxSocial amounts(String payeeId, Period period);

    void enter(String payeeId, Period period, BigDecimal tax, BigDecimal social);
}
