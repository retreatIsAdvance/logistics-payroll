package com.company.payroll.domain.allocation;


import com.company.payroll.domain.common.RuleVersion;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 分摊规则聚合根：定义临时作业组等多人作业的量如何分给各成员，按生效日期维护多版本；同一作业日期命中生效日期最新的版本。
 */
public record AllocationRule(String id, AllocationMethod method, Map<String, BigDecimal> roleRatios,
                             WeightSource weightSource, List<RuleVersion> versions) {

    /** 取覆盖日期的分摊规则版本；重叠时取生效日期最新者。 */
    public Optional<RuleVersion> versionAt(LocalDate date) {
        // 重叠覆盖时取生效日期最新的版本：发布新版本即从生效日起取代旧版本
        return versions.stream().filter(v -> v.covers(date))
                .max(java.util.Comparator.comparing(RuleVersion::effectiveFrom));
    }
}
