package com.company.payroll.adapter.driving.restful;

import com.company.payroll.application.scheme.query.allocation.AllocationRuleResponse;
import com.company.payroll.application.party.PartyAdminCommandService;
import com.company.payroll.application.scheme.query.scheme.PaySchemeResponse;
import com.company.payroll.application.party.PayeeResponse;
import com.company.payroll.application.scheme.query.price.PriceRuleResponse;
import com.company.payroll.application.scheme.command.PublishSchemeVersionRequest;
import com.company.payroll.application.scheme.command.allocation.SaveAllocationRuleRequest;
import com.company.payroll.application.scheme.command.SavePaySchemeRequest;
import com.company.payroll.application.party.SavePayeeRequest;
import com.company.payroll.application.scheme.command.price.SavePriceRuleRequest;
import com.company.payroll.application.party.SaveTeamRequest;
import com.company.payroll.application.scheme.SchemeAdminCommandService;
import com.company.payroll.application.scheme.query.SchemeAdminQueryService;
import com.company.payroll.application.party.TeamResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class SchemeAdminController {

    private final SchemeAdminQueryService queries;
    private final SchemeAdminCommandService commands;
    private final PartyAdminCommandService parties;

    public SchemeAdminController(SchemeAdminQueryService queries, SchemeAdminCommandService commands,
                                 PartyAdminCommandService parties) {
        this.queries = queries;
        this.commands = commands;
        this.parties = parties;
    }

    @GetMapping("/payees")
    public List<PayeeResponse> payees() {
        return queries.payees();
    }

    @PostMapping("/payees")
    public PayeeResponse savePayee(@RequestBody SavePayeeRequest request) {
        return parties.savePayee(request);
    }

    @GetMapping("/teams")
    public List<TeamResponse> teams() {
        return queries.teams();
    }

    @PostMapping("/teams")
    public TeamResponse saveTeam(@RequestBody SaveTeamRequest request) {
        return parties.saveTeam(request);
    }

    @GetMapping("/schemes")
    public List<PaySchemeResponse> schemes() {
        return queries.schemes();
    }

    @PostMapping("/schemes")
    public PaySchemeResponse saveScheme(@RequestBody SavePaySchemeRequest request) {
        return commands.saveScheme(request);
    }

    @PostMapping("/schemes/{id}/publish")
    public PaySchemeResponse publish(@PathVariable String id, @RequestParam String versionNo) {
        return commands.publishVersion(PublishSchemeVersionRequest.of(id, versionNo));
    }

    @GetMapping("/price-rules")
    public List<PriceRuleResponse> priceRules() {
        return queries.priceRules();
    }

    @PostMapping("/price-rules")
    public PriceRuleResponse savePriceRule(@RequestBody SavePriceRuleRequest request) {
        return commands.savePriceRule(request);
    }

    @GetMapping("/allocation-rules")
    public List<AllocationRuleResponse> allocationRules() {
        return queries.allocationRules();
    }

    @PostMapping("/allocation-rules")
    public AllocationRuleResponse saveAllocationRule(@RequestBody SaveAllocationRuleRequest request) {
        return commands.saveAllocationRule(request);
    }
}
