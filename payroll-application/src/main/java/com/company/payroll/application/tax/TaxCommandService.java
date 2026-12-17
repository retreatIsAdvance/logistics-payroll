package com.company.payroll.application.tax;

import com.company.payroll.application.event.DomainEvents;
import com.company.payroll.domain.tax.TaxSocialInputPort;
import com.company.payroll.domain.tax.event.TaxSocialEntered;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 外部税费录入命令服务：录入某计薪主体某周期的税费与社保金额；领域事件「外部税费已录入」触发点。
 */
@Service
public class TaxCommandService {

    private final TaxSocialInputPort taxSocialPort;
    private final DomainEvents events;

    public TaxCommandService(TaxSocialInputPort taxSocialPort, DomainEvents events) {
        this.taxSocialPort = taxSocialPort;
        this.events = events;
    }

    @Transactional
    /** 录入某计薪主体某期间的税费与社保并触发外部税费已录入事件。 */
    public void enter(TaxEntryRequest request) {
        taxSocialPort.enter(request.payeeId(), request.period(), request.tax(), request.social());
        // 领域事件：外部税费已录入
        events.publish(new TaxSocialEntered(events.now(), request.payeeId(), request.period(),
                request.tax(), request.social()));
    }
}
