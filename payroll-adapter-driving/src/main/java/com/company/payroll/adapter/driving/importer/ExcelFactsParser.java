package com.company.payroll.adapter.driving.importer;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.company.payroll.application.fact.FactImportCommandService;
import com.company.payroll.application.fact.ImportAttendanceRequest;
import com.company.payroll.application.fact.ImportResultResponse;
import com.company.payroll.application.fact.ImportWorkRequest;
import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.attendance.AttendanceStatus;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.Shift;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.GroupMember;
import com.company.payroll.domain.work.Ownership;
import com.company.payroll.domain.work.OwnershipType;
import com.company.payroll.domain.work.WorkRecord;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Excel 行 → 领域事实的纯解析工具：只做格式转换，业务校验与入库全部走应用层命令服务。
 */
public final class ExcelFactsParser {

    private ExcelFactsParser() {
    }

    public static ImportResultResponse importWork(InputStream xlsx, FactImportCommandService facts) {
        List<WorkRecord> records = new ArrayList<>();
        List<ImportResultResponse.RejectedResponse> rejected = new ArrayList<>();
        for (WorkRow row : read(xlsx, WorkRow.class)) {
            try {
                records.add(toWorkRecord(row));
            } catch (DomainException e) {
                rejected.add(new ImportResultResponse.RejectedResponse(
                        keyText(row.getSourceSystem(), row.getSourceDocNo(), row.getLineNo()), e.getMessage()));
            }
        }
        return merge(rejected, facts.importWork(ImportWorkRequest.of(records)));
    }

    public static ImportResultResponse importAttendance(InputStream xlsx, FactImportCommandService facts) {
        List<AttendanceRecord> records = new ArrayList<>();
        List<ImportResultResponse.RejectedResponse> rejected = new ArrayList<>();
        for (AttendanceRow row : read(xlsx, AttendanceRow.class)) {
            try {
                records.add(toAttendanceRecord(row));
            } catch (DomainException e) {
                rejected.add(new ImportResultResponse.RejectedResponse(
                        keyText(row.getSourceSystem(), row.getSourceDocNo(), row.getLineNo()), e.getMessage()));
            }
        }
        return merge(rejected, facts.importAttendance(ImportAttendanceRequest.of(records)));
    }

    public static WorkRecord toWorkRecord(WorkRow row) {
        IdempotencyKey key = new IdempotencyKey(
                required(row.getSourceSystem(), "来源系统"),
                required(row.getSourceDocNo(), "源单号"),
                required(row.getLineNo(), "行号"));
        return new WorkRecord(key, required(row.getOrganizationId(), "组织"), ownership(row), trimToNull(row.getProcess()),
                decimal(row.getQuantity(), "数量"), trimToNull(row.getUnit()),
                date(row.getWorkDate(), "作业日期"), shift(row.getShift()), null, FactStatus.RECEIVED,
                trimToNull(row.getReversalOf()), trimToNull(row.getCorrectionReason()));
    }

    public static AttendanceRecord toAttendanceRecord(AttendanceRow row) {
        IdempotencyKey key = new IdempotencyKey(
                required(row.getSourceSystem(), "来源系统"),
                required(row.getSourceDocNo(), "源单号"),
                required(row.getLineNo(), "行号"));
        BigDecimal days = decimal(row.getDays(), "出勤天数");
        BigDecimal scheduledDays = row.getScheduledDays() == null || row.getScheduledDays().isBlank()
                ? days : decimal(row.getScheduledDays(), "应出勤天数");
        AttendanceStatus status = row.getStatus() == null || row.getStatus().isBlank()
                ? AttendanceStatus.PRESENT : parseEnum(AttendanceStatus.class, row.getStatus(), "状态");
        return new AttendanceRecord(key, required(row.getOrganizationId(), "组织"), required(row.getPayeeId(), "计薪主体ID"),
                date(row.getDate(), "日期"), shift(row.getShift()), status,
                decimal(row.getHours(), "出勤工时"), days, scheduledDays);
    }

    private static <T> List<T> read(InputStream xlsx, Class<T> head) {
        try {
            return EasyExcel.read(xlsx).head(head).sheet().doReadSync();
        } catch (ExcelAnalysisException e) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "Excel 文件解析失败: " + e.getMessage());
        }
    }

    private static ImportResultResponse merge(List<ImportResultResponse.RejectedResponse> parseRejected,
                                              ImportResultResponse result) {
        List<ImportResultResponse.RejectedResponse> all = new ArrayList<>(parseRejected);
        all.addAll(result.rejected());
        return new ImportResultResponse(result.accepted(), all);
    }

    private static Ownership ownership(WorkRow row) {
        OwnershipType type = parseEnum(OwnershipType.class, row.getOwnershipType(), "归属类型");
        return switch (type) {
            case PERSONAL -> Ownership.personal(required(row.getPayeeId(), "计薪主体ID"));
            case TEAM -> Ownership.team(required(row.getTeamId(), "班组ID"));
            case TEMP_GROUP -> Ownership.tempGroup(members(row.getMembers()));
        };
    }

    private static List<GroupMember> members(String text) {
        List<GroupMember> members = new ArrayList<>();
        for (String part : required(text, "成员").split(";")) {
            String[] pair = part.trim().split(":");
            if (pair.length != 2 || pair[0].isBlank() || pair[1].isBlank()) {
                throw new DomainException(ExceptionType.IMPORT_VALIDATION, "成员格式应为 payeeId:role，分号分隔: " + part);
            }
            members.add(new GroupMember(pair[0].trim(), pair[1].trim()));
        }
        return members;
    }

    private static String keyText(String sourceSystem, String sourceDocNo, String lineNo) {
        return trimToEmpty(sourceSystem) + "|" + trimToEmpty(sourceDocNo) + "|" + trimToEmpty(lineNo);
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "缺少必填列: " + field);
        }
        return value.trim();
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static BigDecimal decimal(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, field + "格式错误（应为数字）: " + value);
        }
    }

    private static LocalDate date(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, field + "格式应为 yyyy-MM-dd: " + value);
        }
    }

    private static Shift shift(String value) {
        return value == null || value.isBlank() ? Shift.ANY : parseEnum(Shift.class, value, "班次");
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "缺少必填列: " + field);
        }
        try {
            return Enum.valueOf(type, value.trim());
        } catch (IllegalArgumentException e) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, field + "取值非法: " + value);
        }
    }
}
