package com.company.payroll.adapter.driving.restful;

import com.company.payroll.application.payroll.query.AttendanceSourceResponse;
import com.company.payroll.application.payroll.payslip.ConfirmPayslipRequest;
import com.company.payroll.application.payroll.query.CumulativeResponse;
import com.company.payroll.application.payroll.query.PayDetailResponse;
import com.company.payroll.application.payroll.payslip.PayslipCommandService;
import com.company.payroll.application.payroll.query.PayslipQueryService;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.application.payroll.query.WorkSourceResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payslips")
public class PayslipController {

    private final PayslipQueryService slips;
    private final PayslipCommandService slipCommands;

    public PayslipController(PayslipQueryService slips, PayslipCommandService slipCommands) {
        this.slips = slips;
        this.slipCommands = slipCommands;
    }

    @GetMapping
    public List<PayslipResponse> listByRun(@RequestParam String runId, @RequestParam int version) {
        return slips.listByRun(runId, version);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PayslipResponse> get(@PathVariable String id) {
        return slips.get(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/confirm")
    public PayslipResponse confirm(@PathVariable String id) {
        return slipCommands.confirm(ConfirmPayslipRequest.of(id));
    }

    @GetMapping("/{id}/details")
    public List<PayDetailResponse> details(@PathVariable String id) {
        return slips.detailsOf(id);
    }

    @GetMapping("/cumulative/{payeeId}")
    public CumulativeResponse cumulative(@PathVariable String payeeId) {
        return slips.cumulative(payeeId);
    }

    @GetMapping("/{id}/work-source")
    public ResponseEntity<WorkSourceResponse> workSource(@PathVariable String id, @RequestParam String key) {
        return slips.workSource(key).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/attendance-source")
    public ResponseEntity<AttendanceSourceResponse> attendanceSource(@PathVariable String id,
                                                                    @RequestParam String key) {
        return slips.attendanceSource(key).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
