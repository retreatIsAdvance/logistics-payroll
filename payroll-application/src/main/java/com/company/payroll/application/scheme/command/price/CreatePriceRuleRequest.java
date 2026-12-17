package com.company.payroll.application.scheme.command.price;

public record CreatePriceRuleRequest(String id, String process, String unit, String shift, String unitPrice,
                                     String effectiveFrom) {

    public static CreatePriceRuleRequest of(String id, String process, String unit, String shift,
                                            String unitPrice, String effectiveFrom) {
        return new CreatePriceRuleRequest(id, process, unit, shift, unitPrice, effectiveFrom);
    }
}
