package com.company.payroll.application.scheme.command;

public record CopySchemeVersionRequest(String schemeId, String versionNo, String effectiveFrom) {

    public static CopySchemeVersionRequest of(String schemeId, String versionNo, String effectiveFrom) {
        return new CopySchemeVersionRequest(schemeId, versionNo, effectiveFrom);
    }
}
