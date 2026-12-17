package com.company.payroll.application.fact;

import com.company.payroll.domain.work.WorkRecord;

import java.util.List;

public record ImportWorkRequest(List<WorkRecord> records) {

    public static ImportWorkRequest of(List<WorkRecord> records) {
        return new ImportWorkRequest(records);
    }
}
