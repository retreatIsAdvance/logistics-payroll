package com.company.payroll.application.scheme.command;

import java.util.List;

public record SaveSchemeItemsRequest(String schemeId, String versionNo, List<SchemeItemRequest> items) {

    public static SaveSchemeItemsRequest of(String schemeId, String versionNo, List<SchemeItemRequest> items) {
        return new SaveSchemeItemsRequest(schemeId, versionNo, items);
    }
}
