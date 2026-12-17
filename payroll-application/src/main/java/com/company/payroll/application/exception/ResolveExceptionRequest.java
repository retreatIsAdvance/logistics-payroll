package com.company.payroll.application.exception;

public record ResolveExceptionRequest(String id, String note) {

    public static ResolveExceptionRequest of(String id, String note) {
        return new ResolveExceptionRequest(id, note);
    }
}
