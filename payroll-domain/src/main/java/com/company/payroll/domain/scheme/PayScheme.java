package com.company.payroll.domain.scheme;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 薪酬方案聚合根：包含若干版本与薪资项定义，决定适用范围；发布版本将旧已发布版本收口并拒绝无薪资项的版本。
 */
public record PayScheme(String id, String name, Applicability applicability, List<SchemeVersion> versions) {

    /** 取指定版本号，不存在则拒绝。 */
    public SchemeVersion requireVersion(String versionNo) {
        return versions.stream().filter(v -> v.versionNo().equals(versionNo)).findFirst()
                .orElseThrow(() -> new DomainException(ExceptionType.IMPORT_VALIDATION,
                        "方案版本不存在: " + id + "/" + versionNo));
    }

    /** 发布草稿版本：校验状态与薪资项，并收口原已发布版本的生效区间。 */
    public PayScheme publish(String versionNo) {
        SchemeVersion target = requireVersion(versionNo);
        if (target.items().isEmpty()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                    "方案版本无薪资项，不能发布: " + id + "/" + versionNo);
        }
        List<SchemeVersion> published = new ArrayList<>();
        for (SchemeVersion version : versions) {
            if (version.versionNo().equals(versionNo)) {
                published.add(new SchemeVersion(version.versionNo(), version.effectiveFrom(), version.effectiveTo(),
                        VersionStatus.PUBLISHED, version.items()));
            } else if (version.status() == VersionStatus.PUBLISHED) {
                published.add(closeOverlap(version, target.effectiveFrom(), versionNo));
            } else {
                published.add(version);
            }
        }
        return withVersions(published);
    }

    // 新版本发布后旧版本收口到前一天，保证同一周期只命中一个已发布版本
    private SchemeVersion closeOverlap(SchemeVersion published, LocalDate newFrom, String newVersionNo) {
        if (!published.effectiveFrom().isBefore(newFrom)) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION,
                    "已发布版本 " + published.versionNo() + " 生效日期不早于新版本 " + newVersionNo
                            + "，无法发布: " + id);
        }
        if (published.effectiveTo() == null || !published.effectiveTo().isBefore(newFrom)) {
            return new SchemeVersion(published.versionNo(), published.effectiveFrom(), newFrom.minusDays(1),
                    published.status(), published.items());
        }
        return published;
    }

    /** 以新版本清单返回方案副本，保持方案标识与适用范围不变。 */
    public PayScheme withVersions(List<SchemeVersion> newVersions) {
        return new PayScheme(id, name, applicability, List.copyOf(newVersions));
    }
}
