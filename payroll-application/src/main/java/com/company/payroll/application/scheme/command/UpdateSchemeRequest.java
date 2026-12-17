package com.company.payroll.application.scheme.command;

import java.util.List;

public record UpdateSchemeRequest(String schemeId, String name, List<String> positions,
                                  List<String> employmentTypes, List<String> organizationIds) {

    public static UpdateSchemeRequest of(String schemeId, String name, List<String> positions,
                                         List<String> employmentTypes, List<String> organizationIds) {
        return new UpdateSchemeRequest(schemeId, name, positions, employmentTypes, organizationIds);
    }
}
