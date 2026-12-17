package com.company.payroll.application.scheme.command;

public record DeleteSchemeItemRequest(String schemeId, String versionNo, String itemId) {

    public static DeleteSchemeItemRequest of(String schemeId, String versionNo, String itemId) {
        return new DeleteSchemeItemRequest(schemeId, versionNo, itemId);
    }
}
