package com.company.payroll.application.fact;

import com.company.payroll.domain.common.ImportResult;

import java.util.List;

public record ImportResultResponse(int accepted, List<RejectedResponse> rejected) {

    public static ImportResultResponse from(ImportResult result) {
        return new ImportResultResponse(result.accepted(),
                result.rejected().stream().map(RejectedResponse::from).toList());
    }

    public record RejectedResponse(String key, String reason) {

        public static RejectedResponse from(ImportResult.Rejected rejected) {
            return new RejectedResponse(rejected.key(), rejected.reason());
        }
    }
}
