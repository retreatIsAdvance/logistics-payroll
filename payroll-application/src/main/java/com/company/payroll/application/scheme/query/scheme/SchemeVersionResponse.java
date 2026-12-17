package com.company.payroll.application.scheme.query.scheme;

import com.company.payroll.domain.scheme.SchemeVersion;
import com.company.payroll.domain.scheme.VersionStatus;

import java.time.LocalDate;
import java.util.List;

public record SchemeVersionResponse(String versionNo, LocalDate effectiveFrom, LocalDate effectiveTo,
                                    VersionStatus status, List<PayItemResponse> items) {

    public static SchemeVersionResponse from(SchemeVersion v) {
        return new SchemeVersionResponse(v.versionNo(), v.effectiveFrom(), v.effectiveTo(), v.status(),
                v.items().stream().map(PayItemResponse::from).toList());
    }
}
