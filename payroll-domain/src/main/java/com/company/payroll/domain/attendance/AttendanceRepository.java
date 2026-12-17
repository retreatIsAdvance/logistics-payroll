package com.company.payroll.domain.attendance;

import com.company.payroll.domain.common.IdempotencyKey;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 考勤记录仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface AttendanceRepository {
    AttendanceRecord save(AttendanceRecord record);

    Optional<AttendanceRecord> findByKey(IdempotencyKey key);

    List<AttendanceRecord> findByDateBetween(LocalDate from, LocalDate to);

    List<AttendanceRecord> findByPayeeIdAndDateBetween(String payeeId, LocalDate from, LocalDate to);

    List<AttendanceRecord> findAll();
}
