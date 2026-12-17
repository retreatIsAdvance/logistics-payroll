package com.company.payroll.application.payroll.query;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * 算薪批次查询服务：直接经 PayrollQueryDao 读取批次与计价明细视图，不重建聚合。
 */
@Service
public class PayrollRunQueryService {

    private final PayrollQueryDao queryDao;

    public PayrollRunQueryService(PayrollQueryDao queryDao) {
        this.queryDao = queryDao;
    }

    public List<PayrollRunResponse> listRuns() {
        return queryDao.findRuns();
    }

    public Optional<PayrollRunResponse> getRun(String id) {
        return queryDao.findRun(id);
    }

    public List<PayDetailResponse> details(String runId, int version) {
        return queryDao.findDetails(runId, version);
    }
}
