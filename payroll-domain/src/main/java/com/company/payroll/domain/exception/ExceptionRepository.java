package com.company.payroll.domain.exception;

import com.company.payroll.domain.common.Period;

import java.util.List;
import java.util.Optional;

/**
 * 异常记录仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface ExceptionRepository {
    ExceptionRecord save(ExceptionRecord record);

    Optional<ExceptionRecord> findById(String id);

    List<ExceptionRecord> findByStatus(ExceptionStatus status);

    List<ExceptionRecord> findByPayeeIdAndPeriod(String payeeId, Period period);

    List<ExceptionRecord> findAll();
}
