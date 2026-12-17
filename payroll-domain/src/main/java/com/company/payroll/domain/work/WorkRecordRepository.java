package com.company.payroll.domain.work;

import com.company.payroll.domain.common.IdempotencyKey;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 作业记录仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface WorkRecordRepository {
    WorkRecord save(WorkRecord record);

    Optional<WorkRecord> findByKey(IdempotencyKey key);

    List<WorkRecord> findByWorkDateBetween(LocalDate from, LocalDate to);

    List<WorkRecord> findBySourceDocNo(String sourceDocNo);

    List<WorkRecord> findAll();
}
