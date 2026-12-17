package com.company.payroll.adapter.driven.persistence.payroll;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payrollrun.PayrollRunRepository;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PayrollRunPersistenceAdapter implements PayrollRunRepository {

    private final PayrollRunWriteMapper mapper;
    private final PayloadCodec codec;

    public PayrollRunPersistenceAdapter(PayrollRunWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public PayrollRun save(PayrollRun run) {
        mapper.insertOrUpdate(new PayrollRunWriteRow(run.id(), run.period().type().name(),
                run.period().value(), codec.write(run)));
        return run;
    }

    @Override
    public Optional<PayrollRun> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(row -> codec.read(row.payload, PayrollRun.class));
    }

    @Override
    public List<PayrollRun> findByPeriod(Period period) {
        List<PayrollRunWriteRow> rows = mapper.selectList(Wrappers.<PayrollRunWriteRow>query()
                .eq("period_type", period.type().name()).eq("period_value", period.value()));
        return rows.stream().map(row -> codec.read(row.payload, PayrollRun.class)).toList();
    }

    @Override
    public List<PayrollRun> findAll() {
        return mapper.selectList(null).stream().map(row -> codec.read(row.payload, PayrollRun.class)).toList();
    }
}

@Mapper
interface PayrollRunWriteMapper extends BaseMapper<PayrollRunWriteRow> {
}

@TableName("payroll_run")
class PayrollRunWriteRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("period_type")
    public String periodType;

    @TableField("period_value")
    public String periodValue;

    @TableField("payload")
    public String payload;

    public PayrollRunWriteRow() {
    }

    public PayrollRunWriteRow(String id, String periodType, String periodValue, String payload) {
        this.id = id;
        this.periodType = periodType;
        this.periodValue = periodValue;
        this.payload = payload;
    }

    @Override
    public String payload() {
        return payload;
    }
}
