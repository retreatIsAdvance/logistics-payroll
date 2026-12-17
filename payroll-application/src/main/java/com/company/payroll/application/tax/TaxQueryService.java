package com.company.payroll.application.tax;

import com.company.payroll.domain.tax.TaxSocialInputPort;
import org.springframework.stereotype.Service;

/**
 * 外部税费查询服务：按计薪主体与周期读取已录入的税费与社保金额。
 */
@Service
public class TaxQueryService {

    private final TaxSocialInputPort taxSocialPort;

    public TaxQueryService(TaxSocialInputPort taxSocialPort) {
        this.taxSocialPort = taxSocialPort;
    }

    public TaxSocialResponse amounts(TaxQueryRequest request) {
        return TaxSocialResponse.from(taxSocialPort.amounts(request.payeeId(), request.period()));
    }
}
