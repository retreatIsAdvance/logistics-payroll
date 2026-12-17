package com.company.payroll.application.payroll.run;

import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.attendance.AttendanceRepository;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.payee.PayeeRepository;
import com.company.payroll.domain.payrollrun.RunScope;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.WorkRecord;
import com.company.payroll.domain.work.WorkRecordRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import com.company.payroll.application.payroll.model.PayrollFacts;

@Component
/**
 * 跑批事实加载协作者：按周期与范围加载计薪主体、作业与考勤事实，并把已计价作业标记为已计价状态。
 */
public class PayrollRunFactsLoader {

    private final PayeeRepository payeeRepo;
    private final WorkRecordRepository workRepo;
    private final AttendanceRepository attendanceRepo;

    public PayrollRunFactsLoader(PayeeRepository payeeRepo, WorkRecordRepository workRepo,
                                 AttendanceRepository attendanceRepo) {
        this.payeeRepo = payeeRepo;
        this.workRepo = workRepo;
        this.attendanceRepo = attendanceRepo;
    }

    public PayrollFacts load(Period period, RunScope scope) {
        List<Payee> payees = payeeRepo.findAll().stream()
                .filter(p -> p.settlementType() == period.type())
                .toList();
        List<WorkRecord> periodWork = workRepo.findByWorkDateBetween(period.start(), period.end());
        List<AttendanceRecord> periodAttendance = attendanceRepo.findByDateBetween(period.start(), period.end());
        return new PayrollFacts(payees, periodWork, periodAttendance, workRepo.findAll(), attendanceRepo.findAll());
    }

    public void markPriced(Set<String> pricedWorkKeys) {
        for (String keyText : pricedWorkKeys) {
            workRepo.findByKey(IdempotencyKey.parse(keyText))
                    .ifPresent(w -> workRepo.save(w.withStatus(FactStatus.PRICED)));
        }
    }
}
