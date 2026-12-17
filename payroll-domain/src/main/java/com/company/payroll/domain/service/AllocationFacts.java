package com.company.payroll.domain.service;

import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.work.WorkRecord;

import java.util.List;

/**
 * 分摊上下文值对象：提供权重计算所需的作业记录与考勤记录集合。
 */
public record AllocationFacts(List<WorkRecord> workFacts, List<AttendanceRecord> attendanceFacts) {

    public AllocationFacts {
        workFacts = List.copyOf(workFacts);
        attendanceFacts = List.copyOf(attendanceFacts);
    }
}
