package com.company.payroll.application.payroll.query;

import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.Period;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 工资单查询服务：读取工资单、明细与跨期累计；累计按每周期最新批次版本汇总。
 */
@Service
public class PayslipQueryService {

    private final PayrollQueryDao queryDao;

    public PayslipQueryService(PayrollQueryDao queryDao) {
        this.queryDao = queryDao;
    }

    public List<PayslipResponse> listByRun(String runId, int version) {
        return queryDao.findPayslipsByRun(runId, version);
    }

    public Optional<PayslipResponse> get(String id) {
        return queryDao.findPayslip(id);
    }

    public List<PayDetailResponse> detailsOf(String payslipId) {
        PayslipResponse slip = queryDao.findPayslip(payslipId)
                .orElseThrow(() -> new IllegalArgumentException("工资单不存在: " + payslipId));
        return queryDao.findDetailsByPayee(slip.runId(), slip.runVersion(), slip.payeeId());
    }

    public CumulativeResponse cumulative(String payeeId) {
        // 跨期累计按每周期最新批次版本汇总，避免同周期多版本重复计入
        Map<Period, PayslipResponse> latestByPeriod = new LinkedHashMap<>();
        for (PayslipResponse slip : queryDao.findPayslipsByPayee(payeeId)) {
            PayslipResponse current = latestByPeriod.get(slip.period());
            if (current == null || slip.runVersion() > current.runVersion()) {
                latestByPeriod.put(slip.period(), slip);
            }
        }
        BigDecimal gross = sum(latestByPeriod.values(), PayslipResponse::gross);
        BigDecimal deductions = sum(latestByPeriod.values(), PayslipResponse::deductions);
        BigDecimal net = sum(latestByPeriod.values(), PayslipResponse::net);
        return new CumulativeResponse(payeeId, gross, deductions, net);
    }

    private BigDecimal sum(java.util.Collection<PayslipResponse> slips,
                           java.util.function.Function<PayslipResponse, BigDecimal> amount) {
        return slips.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Optional<WorkSourceResponse> workSource(String idempotencyKey) {
        return queryDao.findWorkSource(IdempotencyKey.parse(idempotencyKey).asString());
    }

    public Optional<AttendanceSourceResponse> attendanceSource(String idempotencyKey) {
        return queryDao.findAttendanceSource(IdempotencyKey.parse(idempotencyKey).asString());
    }
}
