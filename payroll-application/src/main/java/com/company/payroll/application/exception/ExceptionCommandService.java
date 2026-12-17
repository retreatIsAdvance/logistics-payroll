package com.company.payroll.application.exception;

import com.company.payroll.application.event.DomainEvents;
import com.company.payroll.domain.exception.ExceptionRecord;
import com.company.payroll.domain.exception.event.ExceptionResolved;
import com.company.payroll.domain.exception.ExceptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 异常处理命令服务：处理异常记录并保存；领域事件「异常记录已处理」触发点。
 */
@Service
public class ExceptionCommandService {

    private final ExceptionRepository exceptionRepo;
    private final DomainEvents events;

    public ExceptionCommandService(ExceptionRepository exceptionRepo, DomainEvents events) {
        this.exceptionRepo = exceptionRepo;
        this.events = events;
    }

    @Transactional
    /** 处理异常记录并触发异常记录已处理事件。 */
    public ExceptionResponse resolve(ResolveExceptionRequest request) {
        ExceptionRecord record = exceptionRepo.findById(request.id())
                .orElseThrow(() -> new IllegalArgumentException("异常不存在: " + request.id()));
        ExceptionRecord resolved = exceptionRepo.save(record.resolve(request.note()));
        // 领域事件：异常记录已处理
        events.publish(new ExceptionResolved(events.now(), resolved.id(), request.note()));
        return ExceptionResponse.from(resolved);
    }
}
