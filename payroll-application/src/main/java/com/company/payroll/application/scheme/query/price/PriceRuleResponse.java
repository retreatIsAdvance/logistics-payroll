package com.company.payroll.application.scheme.query.price;

import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.price.PriceRule;

import java.util.List;

public record PriceRuleResponse(String id, String process, String unit, Shift shift, String cargoType,
                                List<PriceVersionResponse> versions) {

    public static PriceRuleResponse from(PriceRule r) {
        return new PriceRuleResponse(r.id(), r.process(), r.unit(), r.shift(), r.cargoType(),
                r.versions().stream().map(PriceVersionResponse::from).toList());
    }
}
