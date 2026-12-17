package com.company.payroll.application.payroll.model;

import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.work.WorkRecord;

import java.util.List;

public record PayrollFacts(List<Payee> payees, List<WorkRecord> periodWork,
                           List<AttendanceRecord> periodAttendance,
                           List<WorkRecord> allWork, List<AttendanceRecord> allAttendance) {
}
