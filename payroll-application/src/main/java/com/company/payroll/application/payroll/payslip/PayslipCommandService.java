package com.company.payroll.application.payroll.payslip;

import com.company.payroll.application.event.DomainEvents;
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.payslip.event.PayslipConfirmed;
import com.company.payroll.domain.payslip.PayslipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.company.payroll.application.payroll.query.PayslipResponse;

/**
 * 工资单确认命令服务：仅草稿工资单可确认；领域事件「工资单已确认」触发点。
 */
@Service
public class PayslipCommandService {

    private final PayslipRepository payslipRepo;
    private final DomainEvents events;

    public PayslipCommandService(PayslipRepository payslipRepo, DomainEvents events) {
        this.payslipRepo = payslipRepo;
        this.events = events;
    }

    @Transactional
    /** 确认草稿工资单并触发工资单已确认事件。 */
    public PayslipResponse confirm(ConfirmPayslipRequest request) {
        Payslip slip = payslipRepo.findById(request.payslipId())
                .orElseThrow(() -> new IllegalArgumentException("工资单不存在: " + request.payslipId()));
        Payslip confirmed = payslipRepo.save(slip.confirm());
        // 领域事件：工资单已确认
        events.publish(new PayslipConfirmed(events.now(), confirmed.id(), confirmed.payeeId(),
                confirmed.period(), confirmed.net()));
        return PayslipResponse.from(confirmed);
    }
}
