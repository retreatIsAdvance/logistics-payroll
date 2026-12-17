package com.company.payroll.application.fact;

import com.company.payroll.domain.attendance.AttendanceRecord;

import java.util.List;

public record ImportAttendanceRequest(List<AttendanceRecord> records) {

    public static ImportAttendanceRequest of(List<AttendanceRecord> records) {
        return new ImportAttendanceRequest(records);
    }
}
