package com.company.payroll.application.scheme.command;

public record SchemeItemRequest(String id, String name, String order, String calcMethod, String category,
                                String quantitySource, String process, String unit, String shift,
                                String priceRuleRef, String allocationRuleRef, String fixedAmount,
                                String externalKey, String attributionMode, String attributionOrganizationId) {

    public static SchemeItemRequest of(String id, String name, String order, String calcMethod, String category,
                                       String quantitySource, String process, String unit, String shift,
                                       String priceRuleRef, String allocationRuleRef, String fixedAmount,
                                       String externalKey) {
        return of(id, name, order, calcMethod, category, quantitySource, process, unit, shift, priceRuleRef,
                allocationRuleRef, fixedAmount, externalKey, null, null);
    }

    public static SchemeItemRequest of(String id, String name, String order, String calcMethod, String category,
                                       String quantitySource, String process, String unit, String shift,
                                       String priceRuleRef, String allocationRuleRef, String fixedAmount,
                                       String externalKey, String attributionMode, String attributionOrganizationId) {
        return new SchemeItemRequest(id, name, order, calcMethod, category, quantitySource, process, unit, shift,
                priceRuleRef, allocationRuleRef, fixedAmount, externalKey, attributionMode, attributionOrganizationId);
    }
}
