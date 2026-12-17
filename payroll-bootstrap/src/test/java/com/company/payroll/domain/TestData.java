package com.company.payroll.domain;

import com.company.payroll.domain.scheme.Applicability;
import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.attendance.AttendanceStatus;
import com.company.payroll.domain.scheme.item.AttributionMode;
import com.company.payroll.domain.scheme.item.CalcMethod;
import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.GroupMember;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.scheme.item.ItemCategory;
import com.company.payroll.domain.work.Ownership;
import com.company.payroll.domain.scheme.item.PayItem;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.price.PriceVersion;
import com.company.payroll.domain.scheme.item.ProcessFilter;
import com.company.payroll.domain.scheme.item.QuantitySource;
import com.company.payroll.domain.scheme.SchemeVersion;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.scheme.VersionStatus;
import com.company.payroll.domain.work.WorkRecord;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class TestData {

    private TestData() {
    }

    public static IdempotencyKey key(String docNo, String line) {
        return new IdempotencyKey("TEST", docNo, line);
    }

    public static WorkRecord personalWork(String docNo, String line, String payeeId, String process,
                                          String quantity, String unit, LocalDate date, Shift shift) {
        return personalWork("S1", docNo, line, payeeId, process, quantity, unit, date, shift);
    }

    public static WorkRecord personalWork(String organizationId, String docNo, String line, String payeeId,
                                          String process, String quantity, String unit, LocalDate date, Shift shift) {
        return new WorkRecord(key(docNo, line), organizationId, Ownership.personal(payeeId), process,
                new BigDecimal(quantity), unit, date, shift, null, FactStatus.VALIDATED, null, null);
    }

    public static WorkRecord teamWork(String docNo, String line, String teamId, String process,
                                      String quantity, String unit, LocalDate date, Shift shift) {
        return teamWork("S1", docNo, line, teamId, process, quantity, unit, date, shift);
    }

    public static WorkRecord teamWork(String organizationId, String docNo, String line, String teamId, String process,
                                      String quantity, String unit, LocalDate date, Shift shift) {
        return new WorkRecord(key(docNo, line), organizationId, Ownership.team(teamId), process,
                new BigDecimal(quantity), unit, date, shift, null, FactStatus.VALIDATED, null, null);
    }

    public static WorkRecord groupWork(String docNo, String line, List<GroupMember> members, String process,
                                       String quantity, String unit, LocalDate date, Shift shift) {
        return groupWork("S1", docNo, line, members, process, quantity, unit, date, shift);
    }

    public static WorkRecord groupWork(String organizationId, String docNo, String line, List<GroupMember> members,
                                       String process, String quantity, String unit, LocalDate date, Shift shift) {
        return new WorkRecord(key(docNo, line), organizationId, Ownership.tempGroup(members), process,
                new BigDecimal(quantity), unit, date, shift, null, FactStatus.VALIDATED, null, null);
    }

    public static AttendanceRecord attendance(String payeeId, LocalDate date, String hours, String days) {
        return attendance("S1", payeeId, date, hours, days);
    }

    public static AttendanceRecord attendance(String organizationId, String payeeId, LocalDate date,
                                              String hours, String days) {
        return new AttendanceRecord(key("ATT-" + payeeId + "-" + date, "1"), organizationId, payeeId, date, Shift.ANY,
                AttendanceStatus.PRESENT, new BigDecimal(hours), new BigDecimal(days), new BigDecimal(days));
    }

    public static Payee payee(String id, EmploymentType type, String position, String organizationId, String teamId) {
        return new Payee(id, id, type, position, organizationId, teamId, LocalDate.of(2020, 1, 1), null);
    }

    public static PriceVersion priceVersion(String no, String price, LocalDate from, LocalDate to) {
        return new PriceVersion(no, new BigDecimal(price), from, to);
    }

    public static PriceRule priceRule(String id, String process, String unit, Shift shift, PriceVersion... versions) {
        return new PriceRule(id, process, unit, shift, null, List.of(versions));
    }

    public static PayItem fixedItem(String id, String name, String amount, int order) {
        return fixedItem(id, name, amount, AttributionMode.PRIMARY_ORGANIZATION, null, order);
    }

    public static PayItem fixedItem(String id, String name, String amount, AttributionMode mode,
                                    String attributionOrganizationId, int order) {
        return new PayItem(id, name, ItemCategory.EARNING, CalcMethod.FIXED, QuantitySource.NONE,
                null, null, null, new BigDecimal(amount), null, null, mode, attributionOrganizationId, order);
    }

    public static PayItem workItem(String id, String name, String process, String unit, Shift shift,
                                   String priceRuleRef, String allocationRuleRef, int order) {
        return new PayItem(id, name, ItemCategory.EARNING, CalcMethod.QUANTITY, QuantitySource.WORK,
                new ProcessFilter(process, unit, shift), priceRuleRef, allocationRuleRef, null, null, null, order);
    }

    public static PayItem attendanceItem(String id, String name, String unit, String priceRuleRef, int order) {
        return new PayItem(id, name, ItemCategory.EARNING, CalcMethod.QUANTITY, QuantitySource.ATTENDANCE,
                new ProcessFilter("出勤", unit, Shift.ANY), priceRuleRef, null, null, null, null, order);
    }

    public static PayScheme scheme(String id, Applicability applicability, SchemeVersion... versions) {
        return new PayScheme(id, id, applicability, List.of(versions));
    }

    public static SchemeVersion publishedVersion(String no, LocalDate from, LocalDate to, PayItem... items) {
        return new SchemeVersion(no, from, to, VersionStatus.PUBLISHED, List.of(items));
    }

    public static Applicability anyApplicability() {
        return new Applicability(List.of(), List.of(), List.of());
    }
}
