package com.company.payroll.domain.price;


import com.company.payroll.domain.common.Shift;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 单价规则聚合根：按工序、单位、班次匹配作业记录，按生效日期维护多版本单价。
 */
public record PriceRule(String id, String process, String unit, Shift shift, String cargoType,
                        List<PriceVersion> versions) {

    /** 取覆盖日期的单价版本；版本重叠时取生效日期最新者。 */
    public Optional<PriceVersion> versionAt(LocalDate date) {
        // 重叠覆盖时取生效日期最新的版本：发布新版本即从生效日起取代旧版本
        return versions.stream().filter(v -> v.covers(date))
                .max(java.util.Comparator.comparing(PriceVersion::effectiveFrom));
    }

    /** 判断规则计价键（工序×单位×班次）是否匹配。 */
    public boolean matches(String process, String unit, Shift shift) {
        return this.process.equals(process) && this.unit.equals(unit)
                && (this.shift == Shift.ANY || this.shift == shift);
    }

    /** 判断两条规则的计价键是否相同，用于唯一性约束。 */
    public boolean sameKeyAs(PriceRule other) {
        return process.equals(other.process) && unit.equals(other.unit) && shift == other.shift;
    }

    /** 以新版本清单返回规则副本。 */
    public PriceRule withVersions(List<PriceVersion> newVersions) {
        return new PriceRule(id, process, unit, shift, cargoType, List.copyOf(newVersions));
    }
}
