package com.company.payroll.adapter.driving.importer;

import com.alibaba.excel.annotation.ExcelProperty;

public class WorkRow {

    @ExcelProperty("来源系统")
    private String sourceSystem;
    @ExcelProperty("源单号")
    private String sourceDocNo;
    @ExcelProperty("行号")
    private String lineNo;
    @ExcelProperty("组织")
    private String organizationId;
    @ExcelProperty("归属类型")
    private String ownershipType;
    @ExcelProperty("计薪主体ID")
    private String payeeId;
    @ExcelProperty("班组ID")
    private String teamId;
    @ExcelProperty("成员")
    private String members;
    @ExcelProperty("工序")
    private String process;
    @ExcelProperty("数量")
    private String quantity;
    @ExcelProperty("单位")
    private String unit;
    @ExcelProperty("作业日期")
    private String workDate;
    @ExcelProperty("班次")
    private String shift;
    @ExcelProperty("冲销目标键")
    private String reversalOf;
    @ExcelProperty("纠错原因")
    private String correctionReason;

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

    public String getOwnershipType() {
        return ownershipType;
    }

    public void setOwnershipType(String ownershipType) {
        this.ownershipType = ownershipType;
    }

    public String getPayeeId() {
        return payeeId;
    }

    public void setPayeeId(String payeeId) {
        this.payeeId = payeeId;
    }

    public String getTeamId() {
        return teamId;
    }

    public void setTeamId(String teamId) {
        this.teamId = teamId;
    }

    public String getMembers() {
        return members;
    }

    public void setMembers(String members) {
        this.members = members;
    }

    public String getProcess() {
        return process;
    }

    public void setProcess(String process) {
        this.process = process;
    }

    public String getQuantity() {
        return quantity;
    }

    public void setQuantity(String quantity) {
        this.quantity = quantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getWorkDate() {
        return workDate;
    }

    public void setWorkDate(String workDate) {
        this.workDate = workDate;
    }

    public String getShift() {
        return shift;
    }

    public void setShift(String shift) {
        this.shift = shift;
    }

    public String getReversalOf() {
        return reversalOf;
    }

    public void setReversalOf(String reversalOf) {
        this.reversalOf = reversalOf;
    }

    public String getCorrectionReason() {
        return correctionReason;
    }

    public void setCorrectionReason(String correctionReason) {
        this.correctionReason = correctionReason;
    }
}
