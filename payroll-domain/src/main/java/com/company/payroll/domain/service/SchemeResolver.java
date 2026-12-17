package com.company.payroll.domain.service;

import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.scheme.SchemeVersion;

import java.util.ArrayList;
import java.util.List;

/**
 * 方案解析领域服务：按计薪主体适用范围与周期生效区间解析唯一的方案版本，命中不是恰好一个时拒绝算薪。
 */
public class SchemeResolver {

    public record ResolvedScheme(PayScheme scheme, SchemeVersion version) {
    }

    /** 按主组织解析计薪主体唯一适用的方案版本。 */
    public ResolvedScheme resolve(Payee payee, Period period, List<PayScheme> schemes) {
        return resolve(payee, payee.organizationId(), period, schemes);
    }

    /** 按作业/考勤所在组织解析计薪主体唯一适用的方案版本；同一主体不同组织可命中不同方案。 */
    public ResolvedScheme resolve(Payee payee, String organizationId, Period period, List<PayScheme> schemes) {
        List<ResolvedScheme> hits = new ArrayList<>();
        for (PayScheme scheme : schemes) {
            if (!scheme.applicability().matches(payee, organizationId)) {
                continue;
            }
            for (SchemeVersion version : scheme.versions()) {
                if (version.covers(period)) {
                    hits.add(new ResolvedScheme(scheme, version));
                }
            }
        }
        if (hits.size() != 1) {
            throw new DomainException(ExceptionType.SCHEME_RESOLUTION,
                    "计薪主体 " + payee.id() + " 组织 " + organizationId + " 在周期 " + period.value() + " 命中方案版本 " + hits.size() + " 个（应为 1）");
        }
        return hits.get(0);
    }
}
