package com.company.payroll.domain.scheme;


import com.company.payroll.domain.common.Period;
import java.time.LocalDate;
import java.util.List;
import com.company.payroll.domain.scheme.item.PayItem;

/**
 * 方案版本值对象：版本号、生效区间、状态（草稿/已发布/已失效）与薪资项清单；仅已发布版本参与周期命中。
 */
public record SchemeVersion(String versionNo, LocalDate effectiveFrom, LocalDate effectiveTo,
                            VersionStatus status, List<PayItem> items) {

    public boolean covers(Period period) {
        return status == VersionStatus.PUBLISHED
                && !effectiveFrom.isAfter(period.end())
                && (effectiveTo == null || !effectiveTo.isBefore(period.start()));
    }
}
