package com.company.payroll.application.scheme.command;


public record AddSchemeItemRequest(String schemeId, String versionNo, SchemeItemRequest item) {

    public static AddSchemeItemRequest of(String schemeId, String versionNo, SchemeItemRequest item) {
        return new AddSchemeItemRequest(schemeId, versionNo, item);
    }
}
