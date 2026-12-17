package com.company.payroll.adapter.driving.restful;

import com.company.payroll.application.tax.TaxCommandService;
import com.company.payroll.application.tax.TaxEntryRequest;
import com.company.payroll.application.tax.TaxQueryRequest;
import com.company.payroll.application.tax.TaxQueryService;
import com.company.payroll.application.tax.TaxSocialResponse;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/tax")
public class TaxController {

    public record TaxRequest(String payeeId, String periodType, String period, BigDecimal tax, BigDecimal social) {
    }

    private final TaxCommandService taxCommands;
    private final TaxQueryService taxQueries;

    public TaxController(TaxCommandService taxCommands, TaxQueryService taxQueries) {
        this.taxCommands = taxCommands;
        this.taxQueries = taxQueries;
    }

    @PostMapping
    public TaxSocialResponse enter(@RequestBody TaxRequest request) {
        Period period = new Period(PeriodType.valueOf(request.periodType()), request.period());
        taxCommands.enter(TaxEntryRequest.of(request.payeeId(), period, request.tax(), request.social()));
        return taxQueries.amounts(TaxQueryRequest.of(request.payeeId(), period));
    }
}
