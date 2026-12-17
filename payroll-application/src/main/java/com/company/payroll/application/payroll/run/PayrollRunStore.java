package com.company.payroll.application.payroll.run;

import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.exception.ExceptionRecord;
import com.company.payroll.domain.exception.ExceptionRepository;
import com.company.payroll.domain.exception.ExceptionStatus;
import com.company.payroll.domain.paydetail.PayDetail;
import com.company.payroll.domain.paydetail.PayDetailRepository;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payrollrun.PayrollRunRepository;
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.payslip.PayslipRepository;
import com.company.payroll.domain.payslip.PayslipStatus;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.domain.payrollrun.RunStatus;
import com.company.payroll.domain.work.WorkRecord;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
/**
 * 跑批存储协作者：创建/完成批次，保存计价明细、工资单与异常记录，并复制已确认工资单与明细到新批次版本。
 */
public class PayrollRunStore {

    private final PayrollRunRepository runRepo;
    private final PayDetailRepository detailRepo;
    private final PayslipRepository payslipRepo;
    private final ExceptionRepository exceptionRepo;

    public PayrollRunStore(PayrollRunRepository runRepo, PayDetailRepository detailRepo,
                           PayslipRepository payslipRepo, ExceptionRepository exceptionRepo) {
        this.runRepo = runRepo;
        this.detailRepo = detailRepo;
        this.payslipRepo = payslipRepo;
        this.exceptionRepo = exceptionRepo;
    }

    public PayrollRun startRun(Period period, RunScope scope, Instant now) {
        int version = runRepo.findByPeriod(period).stream().mapToInt(PayrollRun::version).max().orElse(0) + 1;
        PayrollRun run = new PayrollRun(UUID.randomUUID().toString(), period, scope, version,
                RunStatus.RUNNING, now);
        return runRepo.save(run);
    }

    public PayrollRun requireRun(String runId) {
        return runRepo.findById(runId)
                .orElseThrow(() -> new IllegalArgumentException("批次不存在: " + runId));
    }

    public Optional<Payslip> confirmedSlip(String payeeId, Period period) {
        return payslipRepo.findByPayeeIdAndPeriod(payeeId, period).stream()
                .filter(s -> s.status() == PayslipStatus.CONFIRMED).findFirst();
    }

    public boolean hasConfirmedSlip(String payeeId, Period period) {
        return payslipRepo.findByPayeeIdAndPeriod(payeeId, period).stream()
                .anyMatch(s -> s.status() == PayslipStatus.CONFIRMED);
    }

    public Payslip saveCopiedSlip(Payslip confirmed, PayrollRun run) {
        return payslipRepo.save(confirmed.copyForRun(run.id(), run.version()));
    }

    public List<PayDetail> copyDetails(Payslip confirmed, PayrollRun run) {
        return detailRepo.findByRunIdAndRunVersion(confirmed.runId(), confirmed.runVersion()).stream()
                .filter(d -> d.payeeId().equals(confirmed.payeeId()))
                .map(d -> d.copyForRun(run.id(), run.version())).toList();
    }

    public boolean adjustedInOtherPeriod(WorkRecord record, Period period) {
        return detailRepo.findBySourceRecordKey(record.key().asString()).stream()
                .map(d -> runRepo.findById(d.runId()).orElseThrow())
                .anyMatch(r -> !r.period().equals(period));
    }

    public boolean hasOpenException(String payeeId, Period period) {
        return exceptionRepo.findByPayeeIdAndPeriod(payeeId, period).stream()
                .anyMatch(e -> e.status() == ExceptionStatus.OPEN);
    }

    public PayrollRun completeRun(PayrollRun run, List<PayDetail> details, List<Payslip> slips,
                                  List<ExceptionRecord> exceptions) {
        detailRepo.saveAll(details);
        slips.forEach(payslipRepo::save);
        exceptions.forEach(exceptionRepo::save);
        return runRepo.save(run.withStatus(RunStatus.COMPLETED));
    }
}
