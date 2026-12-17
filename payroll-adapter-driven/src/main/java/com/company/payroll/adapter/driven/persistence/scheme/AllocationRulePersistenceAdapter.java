package com.company.payroll.adapter.driven.persistence.scheme;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.allocation.AllocationRuleRepository;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class AllocationRulePersistenceAdapter implements AllocationRuleRepository {

    private final AllocationRuleWriteMapper mapper;
    private final PayloadCodec codec;

    public AllocationRulePersistenceAdapter(AllocationRuleWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public AllocationRule save(AllocationRule rule) {
        mapper.insertOrUpdate(new AllocationRuleWriteRow(rule.id(), codec.write(rule)));
        return rule;
    }

    @Override
    public Optional<AllocationRule> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id))
                .map(row -> codec.read(row.payload, AllocationRule.class));
    }

    @Override
    public List<AllocationRule> findAll() {
        return mapper.selectList(null).stream()
                .map(row -> codec.read(row.payload, AllocationRule.class)).toList();
    }
}

@Mapper
interface AllocationRuleWriteMapper extends BaseMapper<AllocationRuleWriteRow> {
}

@TableName("allocation_rule")
class AllocationRuleWriteRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    public AllocationRuleWriteRow() {
    }

    public AllocationRuleWriteRow(String id, String payload) {
        this.id = id;
        this.payload = payload;
    }

    @Override
    public String payload() {
        return payload;
    }
}
