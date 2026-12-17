package com.company.payroll.domain.paydetail;


import java.util.List;

/**
 * 计价明细仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface PayDetailRepository {
    void saveAll(List<PayDetail> details);

    List<PayDetail> findByRunIdAndRunVersion(String runId, int runVersion);

    List<PayDetail> findBySourceRecordKey(String sourceRecordKey);
}
