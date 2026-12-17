package com.company.payroll.adapter.driving.web;

import com.company.payroll.application.payroll.payslip.ConfirmPayslipRequest;
import com.company.payroll.application.payroll.query.PayrollRunQueryService;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.payslip.PayslipCommandService;
import com.company.payroll.application.payroll.query.PayslipQueryService;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.application.payroll.query.AttendanceSourceResponse;
import com.company.payroll.application.payroll.query.WorkSourceResponse;
import com.company.payroll.application.scheme.query.SchemeAdminQueryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/payslips")
public class PayslipPageController {

    private final PayslipQueryService slips;
    private final PayslipCommandService slipCommands;
    private final PayrollRunQueryService runs;
    private final SchemeAdminQueryService admin;

    public PayslipPageController(PayslipQueryService slips, PayslipCommandService slipCommands,
                                 PayrollRunQueryService runs, SchemeAdminQueryService admin) {
        this.slips = slips;
        this.slipCommands = slipCommands;
        this.runs = runs;
        this.admin = admin;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String runId,
                       @RequestParam(required = false) Integer version, Model model) {
        List<PayrollRunResponse> allRuns = runs.listRuns().stream()
                .sorted(Comparator.comparing(PayrollRunResponse::createdAt).reversed()).toList();
        PayrollRunResponse current = resolveRun(allRuns, runId);
        int currentVersion = version != null ? version : current.version();
        model.addAttribute("runs", allRuns);
        model.addAttribute("currentRun", current);
        model.addAttribute("currentVersion", currentVersion);
        model.addAttribute("slips", slips.listByRun(current.id(), currentVersion));
        model.addAttribute("payeeNames", PayeeNames.of(admin));
        return "payslips";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable String id, Model model) {
        PayslipResponse slip = requireSlip(id);
        Map<String, String> itemNames = new LinkedHashMap<>();
        slip.items().forEach(i -> itemNames.put(i.payItemId(), i.name()));
        model.addAttribute("slip", slip);
        model.addAttribute("payeeName", PayeeNames.of(admin).getOrDefault(slip.payeeId(), slip.payeeId()));
        model.addAttribute("details", slips.detailsOf(id));
        model.addAttribute("itemNames", itemNames);
        return "payslip-detail";
    }

    @GetMapping("/{id}/source")
    public String source(@PathVariable String id,
                         @RequestParam String key,
                         @RequestParam(defaultValue = "WORK") String kind, Model model) {
        requireSlip(id);
        model.addAttribute("slipId", id);
        model.addAttribute("key", key);
        if ("ATTENDANCE".equalsIgnoreCase(kind)) {
            putAttendanceSource(model, key, "源考勤记录不存在: ");
        } else {
            WorkSourceResponse work = slips.workSource(key).orElse(null);
            if (work != null) {
                model.addAttribute("work", work);
                model.addAttribute("kind", "WORK");
            } else {
                // 明细来源键与来源类型不一致时按另一侧回退查找
                putAttendanceSource(model, key, "源记录不存在: ");
            }
        }
        return "source";
    }

    private void putAttendanceSource(Model model, String key, String missingMessage) {
        AttendanceSourceResponse record = slips.attendanceSource(key)
                .orElseThrow(() -> new IllegalArgumentException(missingMessage + key));
        model.addAttribute("attendance", record);
        model.addAttribute("kind", "ATTENDANCE");
    }

    @PostMapping("/{id}/confirm")
    public String confirm(@PathVariable String id, RedirectAttributes ra) {
        PayslipResponse slip = requireSlip(id);
        slipCommands.confirm(ConfirmPayslipRequest.of(id));
        ra.addFlashAttribute("success", "工资单已确认：" + PayeeNames.of(admin).getOrDefault(slip.payeeId(), slip.payeeId())
                + " " + slip.period().value());
        return "redirect:/payslips?runId=" + slip.runId() + "&version=" + slip.runVersion();
    }

    private PayslipResponse requireSlip(String id) {
        return slips.get(id).orElseThrow(() -> new IllegalArgumentException("工资单不存在: " + id));
    }

    private PayrollRunResponse resolveRun(List<PayrollRunResponse> allRuns, String runId) {
        if (runId != null && !runId.isBlank()) {
            return runs.getRun(runId).orElseThrow(() -> new IllegalArgumentException("批次不存在: " + runId));
        }
        return allRuns.stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("暂无算薪批次，请先到「算薪」页面跑批"));
    }
}
