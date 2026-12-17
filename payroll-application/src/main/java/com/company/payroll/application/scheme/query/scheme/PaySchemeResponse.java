package com.company.payroll.application.scheme.query.scheme;

import com.company.payroll.domain.scheme.PayScheme;

import java.util.List;

public record PaySchemeResponse(String id, String name, ApplicabilityResponse applicability,
                                List<SchemeVersionResponse> versions) {

    public static PaySchemeResponse from(PayScheme s) {
        return new PaySchemeResponse(s.id(), s.name(), ApplicabilityResponse.from(s.applicability()),
                s.versions().stream().map(SchemeVersionResponse::from).toList());
    }
}
