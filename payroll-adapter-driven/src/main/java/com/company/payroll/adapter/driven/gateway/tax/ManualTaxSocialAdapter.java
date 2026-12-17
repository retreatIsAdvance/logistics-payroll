package com.company.payroll.adapter.driven.gateway.tax;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.tax.TaxSocial;
import com.company.payroll.domain.tax.TaxSocialInputPort;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class ManualTaxSocialAdapter implements TaxSocialInputPort {

    private final TaxSocialEntryWriteMapper mapper;

    public ManualTaxSocialAdapter(TaxSocialEntryWriteMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public TaxSocial amounts(String payeeId, Period period) {
        return Optional.ofNullable(mapper.selectById(entryId(payeeId, period)))
                .map(row -> new TaxSocial(row.tax, row.social))
                .orElseGet(TaxSocial::zero);
    }

    @Override
    public void enter(String payeeId, Period period, BigDecimal tax, BigDecimal social) {
        TaxSocialEntryWriteRow row = new TaxSocialEntryWriteRow();
        row.id = entryId(payeeId, period);
        row.payeeId = payeeId;
        row.periodType = period.type().name();
        row.periodValue = period.value();
        row.tax = tax;
        row.social = social;
        mapper.insertOrUpdate(row);
    }

    private String entryId(String payeeId, Period period) {
        return payeeId + "|" + period.type().name() + "|" + period.value();
    }
}

@Mapper
interface TaxSocialEntryWriteMapper extends BaseMapper<TaxSocialEntryWriteRow> {
}

@TableName("tax_social_entry")
class TaxSocialEntryWriteRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payee_id")
    public String payeeId;

    @TableField("period_type")
    public String periodType;

    @TableField("period_value")
    public String periodValue;

    @TableField("tax")
    public BigDecimal tax;

    @TableField("social")
    public BigDecimal social;

    public TaxSocialEntryWriteRow() {
    }
}
