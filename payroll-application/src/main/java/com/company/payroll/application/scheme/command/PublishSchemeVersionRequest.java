package com.company.payroll.application.scheme.command;

public record PublishSchemeVersionRequest(String schemeId, String versionNo) {

    public static PublishSchemeVersionRequest of(String schemeId, String versionNo) {
        return new PublishSchemeVersionRequest(schemeId, versionNo);
    }
}
