package com.company.payroll.application.scheme.query.scheme;

import com.company.payroll.domain.scheme.item.AttributionMode;
import com.company.payroll.domain.scheme.item.CalcMethod;
import com.company.payroll.domain.scheme.item.ItemCategory;
import com.company.payroll.domain.scheme.item.PayItem;
import com.company.payroll.domain.scheme.item.QuantitySource;

import java.math.BigDecimal;

public record PayItemResponse(String id, String name, ItemCategory category, CalcMethod calcMethod,
                              QuantitySource quantitySource, ProcessFilterResponse processFilter,
                              String priceRuleRef, String allocationRuleRef, BigDecimal fixedAmount,
                              String formula, String externalKey, AttributionMode attributionMode,
                              String attributionOrganizationId, int order) {

    public static PayItemResponse from(PayItem i) {
        return new PayItemResponse(i.id(), i.name(), i.category(), i.calcMethod(), i.quantitySource(),
                ProcessFilterResponse.from(i.processFilter()), i.priceRuleRef(), i.allocationRuleRef(),
                i.fixedAmount(), i.formula(), i.externalKey(), i.attributionMode(),
                i.attributionOrganizationId(), i.order());
    }
}
