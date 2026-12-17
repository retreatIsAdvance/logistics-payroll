package com.company.payroll.adapter.driving.restful;

import com.company.payroll.application.payroll.query.PayDetailResponse;
import com.company.payroll.application.payroll.run.PayrollRunCommandService;
import com.company.payroll.application.payroll.query.PayrollRunQueryService;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.run.RecalculatePayrollRunRequest;
import com.company.payroll.application.payroll.run.StartPayrollRunRequest;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payrollrun.RunScope;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/runs")
public class RunController {

    public record RunRequest(String periodType, String period, List<String> organizationIds, List<String> schemeIds) {
        public RunRequest {
            organizationIds = organizationIds == null ? List.of() : organizationIds;
            schemeIds = schemeIds == null ? List.of() : schemeIds;
        }
    }

    private final PayrollRunQueryService runs;
    private final PayrollRunCommandService runCommands;

    public RunController(PayrollRunQueryService runs, PayrollRunCommandService runCommands) {
        this.runs = runs;
        this.runCommands = runCommands;
    }

    @PostMapping
    public PayrollRunResponse run(@RequestBody RunRequest request) {
        Period period = new Period(PeriodType.valueOf(request.periodType()), request.period());
        RunScope scope = new RunScope(request.organizationIds(), request.schemeIds());
        return runCommands.run(StartPayrollRunRequest.of(period, scope));
    }

    @PostMapping("/{id}/recalculate")
    public PayrollRunResponse recalculate(@PathVariable String id) {
        return runCommands.recalculate(RecalculatePayrollRunRequest.of(id));
    }

    @GetMapping
    public List<PayrollRunResponse> list() {
        return runs.listRuns();
    }

    @GetMapping("/{id}")
    public ResponseEntity<PayrollRunResponse> get(@PathVariable String id) {
        return runs.getRun(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/details")
    public List<PayDetailResponse> details(@PathVariable String id, @RequestParam int version) {
        return runs.details(id, version);
    }
}
