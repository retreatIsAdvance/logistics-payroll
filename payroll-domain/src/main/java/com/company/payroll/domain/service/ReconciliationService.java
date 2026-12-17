package com.company.payroll.domain.service;

import com.company.payroll.domain.exception.ExceptionType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 对账领域服务：比对作业与考勤事实日期，生成有作业无考勤/有考勤无作业异常。
 */
public class ReconciliationService {

    public record Issue(ExceptionType type, LocalDate date, String message) {
    }

    public List<Issue> reconcile(Set<LocalDate> workDates, Set<LocalDate> attendanceDates,
                                 boolean schemeHasWorkItems, boolean exemptFromAttendance) {
        List<Issue> issues = new ArrayList<>();
        if (!exemptFromAttendance) {
            for (LocalDate date : workDates) {
                if (!attendanceDates.contains(date)) {
                    issues.add(new Issue(ExceptionType.WORK_WITHOUT_ATTENDANCE, date,
                            date + " 有作业记录但无考勤记录"));
                }
            }
        }
        if (schemeHasWorkItems) {
            for (LocalDate date : attendanceDates) {
                if (!workDates.contains(date)) {
                    issues.add(new Issue(ExceptionType.ATTENDANCE_WITHOUT_WORK, date,
                            date + " 有考勤记录但无作业记录"));
                }
            }
        }
        return issues;
    }
}
