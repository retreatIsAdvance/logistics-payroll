package com.company.payroll.application.scheme.command.price;

import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.price.PriceVersion;

import java.util.List;

public record SavePriceRuleRequest(String id, String process, String unit, Shift shift, String cargoType,
                                   List<PriceVersion> versions) {

    public static SavePriceRuleRequest from(PriceRule r) {
        return new SavePriceRuleRequest(r.id(), r.process(), r.unit(), r.shift(), r.cargoType(), r.versions());
    }

    public PriceRule toDomain() {
        return new PriceRule(id, process, unit, shift, cargoType, versions == null ? List.of() : versions);
    }
}
