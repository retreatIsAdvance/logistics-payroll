package com.company.payroll.adapter.driven.persistence.scheme;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.price.PriceRuleRepository;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PriceRulePersistenceAdapter implements PriceRuleRepository {

    private final PriceRuleWriteMapper mapper;
    private final PayloadCodec codec;

    public PriceRulePersistenceAdapter(PriceRuleWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public PriceRule save(PriceRule rule) {
        mapper.insertOrUpdate(new PriceRuleWriteRow(rule.id(), codec.write(rule)));
        return rule;
    }

    @Override
    public Optional<PriceRule> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(row -> codec.read(row.payload, PriceRule.class));
    }

    @Override
    public List<PriceRule> findAll() {
        return mapper.selectList(null).stream().map(row -> codec.read(row.payload, PriceRule.class)).toList();
    }
}

@Mapper
interface PriceRuleWriteMapper extends BaseMapper<PriceRuleWriteRow> {
}

@TableName("price_rule")
class PriceRuleWriteRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    public PriceRuleWriteRow() {
    }

    public PriceRuleWriteRow(String id, String payload) {
        this.id = id;
        this.payload = payload;
    }

    @Override
    public String payload() {
        return payload;
    }
}
