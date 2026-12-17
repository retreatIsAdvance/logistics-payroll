package com.company.payroll.application.scheme.command;

import java.util.List;

public record CreateSchemeRequest(String id, String name, List<String> positions, List<String> employmentTypes,
                                  List<String> organizationIds, String effectiveFrom) {

    public static CreateSchemeRequest of(String id, String name, List<String> positions,
                                         List<String> employmentTypes, List<String> organizationIds,
                                         String effectiveFrom) {
        return new CreateSchemeRequest(id, name, positions, employmentTypes, organizationIds, effectiveFrom);
    }
}
