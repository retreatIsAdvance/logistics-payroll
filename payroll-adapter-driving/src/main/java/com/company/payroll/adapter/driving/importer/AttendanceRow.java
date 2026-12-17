package com.company.payroll.adapter.driving.importer;

import com.alibaba.excel.annotation.ExcelProperty;

public class AttendanceRow {

    @ExcelProperty("来源系统")
    private String sourceSystem;
    @ExcelProperty("源单号")
    private String sourceDocNo;
    @ExcelProperty("行号")
    private String lineNo;
    @ExcelProperty("组织")
    private String organizationId;
    @ExcelProperty("计薪主体ID")
    private String payeeId;
    @ExcelProperty("日期")
    private String date;
    @ExcelProperty("班次")
    private String shift;
    @ExcelProperty("状态")
    private String status;
    @ExcelProperty("出勤工时")
    private String hours;
    @ExcelProperty("出勤天数")
    private String days;
    @ExcelProperty("应出勤天数")
    private String scheduledDays;

    public String getSourceSystem() {
        return sourceSystem;
    }

    public void setSourceSystem(String sourceSystem) {
        this.sourceSystem = sourceSystem;
    }

    public String getSourceDocNo() {
        return sourceDocNo;
    }

    public void setSourceDocNo(String sourceDocNo) {
        this.sourceDocNo = sourceDocNo;
    }

    public String getLineNo() {
        return lineNo;
    }

    public void setLineNo(String lineNo) {
        this.lineNo = lineNo;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public void setOrganizationId(String organizationId) {
        this.organizationId = organizationId;
    }

    public String getPayeeId() {
        return payeeId;
    }

    public void setPayeeId(String payeeId) {
        this.payeeId = payeeId;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getShift() {
        return shift;
    }

    public void setShift(String shift) {
        this.shift = shift;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getHours() {
        return hours;
    }

    public void setHours(String hours) {
        this.hours = hours;
    }

    public String getDays() {
        return days;
    }

    public void setDays(String days) {
        this.days = days;
    }

    public String getScheduledDays() {
        return scheduledDays;
    }

    public void setScheduledDays(String scheduledDays) {
        this.scheduledDays = scheduledDays;
    }
}
