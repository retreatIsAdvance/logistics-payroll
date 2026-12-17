package com.company.payroll.domain.attendance;


import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.TestData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttendanceRecordTest {

    private static final LocalDate DATE = LocalDate.of(2026, 11, 10);

    @Test
    void valid_attendance_record_passes_import_validation() {
        AttendanceRecord record = TestData.attendance("P1", DATE, "8", "1");
        assertThatCode(record::validateForImport).doesNotThrowAnyException();
    }

    @Test
    void organization_is_required_for_import() {
        AttendanceRecord noOrganization = new AttendanceRecord(TestData.key("ATT0", "1"), "", "P1", DATE, Shift.ANY,
                AttendanceStatus.PRESENT, new BigDecimal("8"), new BigDecimal("1"), new BigDecimal("1"));
        assertThatThrownBy(noOrganization::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("考勤记录缺少组织");
    }

    @Test
    void present_and_overtime_count_as_attendance() {
        AttendanceRecord present = TestData.attendance("P1", DATE, "8", "1");
        assertThat(present.countsAsAttendance()).isTrue();

        AttendanceRecord overtime = new AttendanceRecord(TestData.key("ATT4", "1"), "S1", "P1", DATE, Shift.DAY,
                AttendanceStatus.OVERTIME, new BigDecimal("10"), new BigDecimal("1"), new BigDecimal("1"));
        assertThat(overtime.countsAsAttendance()).isTrue();

        AttendanceRecord absent = new AttendanceRecord(TestData.key("ATT5", "1"), "S1", "P1", DATE, Shift.DAY,
                AttendanceStatus.ABSENT, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("1"));
        assertThat(absent.countsAsAttendance()).isFalse();
        assertThat(new AttendanceRecord(TestData.key("ATT6", "1"), "S1", "P1", DATE, Shift.DAY,
                AttendanceStatus.LEAVE, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("1"))
                .countsAsAttendance()).isFalse();
    }

    @Test
    void missing_date_hours_or_days_is_rejected() {
        AttendanceRecord noDate = new AttendanceRecord(TestData.key("ATT1", "1"), "S1", "P1", null, Shift.ANY,
                AttendanceStatus.PRESENT, new BigDecimal("8"), new BigDecimal("1"), new BigDecimal("1"));
        assertThatThrownBy(noDate::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("考勤记录缺少日期/工时/天数");

        AttendanceRecord noHours = new AttendanceRecord(TestData.key("ATT2", "1"), "S1", "P1", DATE, Shift.ANY,
                AttendanceStatus.PRESENT, null, new BigDecimal("1"), new BigDecimal("1"));
        assertThatThrownBy(noHours::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("考勤记录缺少日期/工时/天数");

        AttendanceRecord noDays = new AttendanceRecord(TestData.key("ATT3", "1"), "S1", "P1", DATE, Shift.ANY,
                AttendanceStatus.PRESENT, new BigDecimal("8"), null, new BigDecimal("1"));
        assertThatThrownBy(noDays::validateForImport)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("考勤记录缺少日期/工时/天数");
    }
}
