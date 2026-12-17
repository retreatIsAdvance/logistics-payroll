package com.company.payroll.application.scheme.query;

import com.company.payroll.domain.common.RuleVersion;

import java.time.LocalDate;

public record RuleVersionResponse(String versionNo, LocalDate effectiveFrom, LocalDate effectiveTo) {

    public static RuleVersionResponse from(RuleVersion v) {
        return new RuleVersionResponse(v.versionNo(), v.effectiveFrom(), v.effectiveTo());
    }
}
