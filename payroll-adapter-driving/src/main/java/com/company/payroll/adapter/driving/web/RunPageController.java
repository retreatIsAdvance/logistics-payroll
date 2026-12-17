package com.company.payroll.adapter.driving.web;

import com.company.payroll.application.payroll.run.PayrollRunCommandService;
import com.company.payroll.application.payroll.query.PayrollRunQueryService;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.query.PayslipQueryService;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.application.payroll.run.RecalculatePayrollRunRequest;
import com.company.payroll.application.payroll.run.StartPayrollRunRequest;
import com.company.payroll.application.scheme.query.SchemeAdminQueryService;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.common.PeriodType;
import com.company.payroll.domain.payrollrun.RunScope;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import com.company.payroll.adapter.driving.web.form.RunForm;

@Controller
@RequestMapping("/runs")
public class RunPageController {

    public record CompareRow(String payeeId, String payeeName, BigDecimal oldNet, BigDecimal newNet, BigDecimal diff) {
    }

    private final PayrollRunQueryService runs;
    private final PayrollRunCommandService runCommands;
    private final PayslipQueryService slips;
    private final SchemeAdminQueryService admin;

    public RunPageController(PayrollRunQueryService runs, PayrollRunCommandService runCommands,
                             PayslipQueryService slips, SchemeAdminQueryService admin) {
        this.runs = runs;
        this.runCommands = runCommands;
        this.slips = slips;
        this.admin = admin;
    }

    @GetMapping
    public String runs(Model model) {
        model.addAttribute("runs", sortedRuns());
        return "runs";
    }

    @PostMapping
    public String run(@ModelAttribute RunForm form, RedirectAttributes ra) {
        Period period = new Period(PeriodType.valueOf(form.periodType().trim()), form.period().trim());
        RunScope scope = new RunScope(split(form.organizationIds()), split(form.schemeIds()));
        PayrollRunResponse run = runCommands.run(StartPayrollRunRequest.of(period, scope));
        ra.addFlashAttribute("success", "算薪批次完成：" + label(run));
        return "redirect:/runs";
    }

    @PostMapping("/{id}/recalculate")
    public String recalculate(@PathVariable String id, RedirectAttributes ra) {
        PayrollRunResponse run = runCommands.recalculate(RecalculatePayrollRunRequest.of(id));
        ra.addFlashAttribute("success", "重算完成，生成新版本：" + label(run));
        return "redirect:/runs";
    }

    @GetMapping("/compare")
    public String compare(@RequestParam String a, @RequestParam String b, Model model) {
        RunVersionRef left = RunVersionRef.parse(a);
        RunVersionRef right = RunVersionRef.parse(b);
        PayrollRunResponse runA = requireRun(left.runId());
        PayrollRunResponse runB = requireRun(right.runId());
        model.addAttribute("rows", compareRows(runA, left.version(), runB, right.version()));
        model.addAttribute("labelA", label(runA) + " v" + left.version());
        model.addAttribute("labelB", label(runB) + " v" + right.version());
        return "compare";
    }

    private PayrollRunResponse requireRun(String id) {
        return runs.getRun(id).orElseThrow(() -> new IllegalArgumentException("批次不存在: " + id));
    }

    private List<CompareRow> compareRows(PayrollRunResponse runA, int versionA,
                                         PayrollRunResponse runB, int versionB) {
        Map<String, BigDecimal> netA = netByPayee(slips.listByRun(runA.id(), versionA));
        Map<String, BigDecimal> netB = netByPayee(slips.listByRun(runB.id(), versionB));
        Map<String, String> names = PayeeNames.of(admin);
        List<CompareRow> rows = new ArrayList<>();
        for (String payeeId : new TreeSet<>(union(netA, netB))) {
            BigDecimal oldNet = netA.get(payeeId);
            BigDecimal newNet = netB.get(payeeId);
            BigDecimal diff = oldNet != null && newNet != null ? newNet.subtract(oldNet) : null;
            rows.add(new CompareRow(payeeId, names.getOrDefault(payeeId, payeeId), oldNet, newNet, diff));
        }
        return rows;
    }

    private List<PayrollRunResponse> sortedRuns() {
        return runs.listRuns().stream()
                .sorted(Comparator.comparing(PayrollRunResponse::createdAt).reversed()).toList();
    }

    private Map<String, BigDecimal> netByPayee(List<PayslipResponse> list) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        list.forEach(s -> map.put(s.payeeId(), s.net()));
        return map;
    }

    private List<String> union(Map<String, BigDecimal> a, Map<String, BigDecimal> b) {
        List<String> ids = new ArrayList<>(a.keySet());
        b.keySet().stream().filter(id -> !ids.contains(id)).forEach(ids::add);
        return ids;
    }

    private List<String> split(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    static String label(PayrollRunResponse run) {
        return run.period().type() + " " + run.period().value() + " v" + run.version();
    }

    private record RunVersionRef(String runId, int version) {
        static RunVersionRef parse(String raw) {
            String[] parts = raw.split("\\|");
            return new RunVersionRef(parts[0], Integer.parseInt(parts[1]));
        }
    }
}
