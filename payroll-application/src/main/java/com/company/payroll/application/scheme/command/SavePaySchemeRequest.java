package com.company.payroll.application.scheme.command;

import com.company.payroll.domain.scheme.Applicability;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.scheme.SchemeVersion;

import java.util.List;

public record SavePaySchemeRequest(String id, String name, Applicability applicability,
                                   List<SchemeVersion> versions) {

    public static SavePaySchemeRequest from(PayScheme s) {
        return new SavePaySchemeRequest(s.id(), s.name(), s.applicability(), s.versions());
    }

    public PayScheme toDomain() {
        return new PayScheme(id, name, applicability, versions == null ? List.of() : versions);
    }
}
