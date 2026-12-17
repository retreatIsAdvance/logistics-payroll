package com.company.payroll.application.payroll.query;

import java.util.List;
import java.util.Optional;

public interface PayrollQueryDao {

    List<PayrollRunResponse> findRuns();

    Optional<PayrollRunResponse> findRun(String id);

    List<PayDetailResponse> findDetails(String runId, int runVersion);

    Optional<PayslipResponse> findPayslip(String id);

    List<PayslipResponse> findPayslipsByRun(String runId, int runVersion);

    List<PayDetailResponse> findDetailsByPayee(String runId, int runVersion, String payeeId);

    List<PayslipResponse> findPayslipsByPayee(String payeeId);

    Optional<WorkSourceResponse> findWorkSource(String idempotencyKey);

    Optional<AttendanceSourceResponse> findAttendanceSource(String idempotencyKey);
}
