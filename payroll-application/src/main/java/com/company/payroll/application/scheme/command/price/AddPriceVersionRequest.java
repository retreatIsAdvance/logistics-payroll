package com.company.payroll.application.scheme.command.price;

public record AddPriceVersionRequest(String ruleId, String unitPrice, String effectiveFrom) {

    public static AddPriceVersionRequest of(String ruleId, String unitPrice, String effectiveFrom) {
        return new AddPriceVersionRequest(ruleId, unitPrice, effectiveFrom);
    }
}
