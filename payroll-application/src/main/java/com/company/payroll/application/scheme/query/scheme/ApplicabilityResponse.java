package com.company.payroll.application.scheme.query.scheme;

import com.company.payroll.domain.scheme.Applicability;

import java.util.List;

public record ApplicabilityResponse(List<String> positions, List<String> employmentTypes, List<String> organizationIds) {

    public static ApplicabilityResponse from(Applicability a) {
        return new ApplicabilityResponse(a.positions(), a.employmentTypes(), a.organizationIds());
    }

    public Applicability toDomain() {
        return new Applicability(positions, employmentTypes, organizationIds);
    }
}
