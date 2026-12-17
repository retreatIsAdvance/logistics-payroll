package com.company.payroll.adapter.driven.persistence.exception;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.exception.ExceptionRecord;
import com.company.payroll.domain.exception.ExceptionRepository;
import com.company.payroll.domain.exception.ExceptionStatus;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ExceptionPersistenceAdapter implements ExceptionRepository {

    private final ExceptionWriteMapper mapper;
    private final PayloadCodec codec;

    public ExceptionPersistenceAdapter(ExceptionWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public ExceptionRecord save(ExceptionRecord record) {
        ExceptionWriteRow row = new ExceptionWriteRow();
        row.id = record.id();
        row.payeeId = record.payeeId();
        row.status = record.status().name();
        row.periodType = record.period().type().name();
        row.periodValue = record.period().value();
        row.payload = codec.write(record);
        mapper.insertOrUpdate(row);
        return record;
    }

    @Override
    public Optional<ExceptionRecord> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id))
                .map(row -> codec.read(row.payload, ExceptionRecord.class));
    }

    @Override
    public List<ExceptionRecord> findByStatus(ExceptionStatus status) {
        return readAll(mapper.selectList(Wrappers.<ExceptionWriteRow>query().eq("status", status.name())));
    }

    @Override
    public List<ExceptionRecord> findByPayeeIdAndPeriod(String payeeId, Period period) {
        return readAll(mapper.selectList(Wrappers.<ExceptionWriteRow>query()
                .eq("payee_id", payeeId)
                .eq("period_type", period.type().name())
                .eq("period_value", period.value())));
    }

    @Override
    public List<ExceptionRecord> findAll() {
        return readAll(mapper.selectList(null));
    }

    private List<ExceptionRecord> readAll(List<ExceptionWriteRow> rows) {
        return rows.stream().map(row -> codec.read(row.payload, ExceptionRecord.class)).toList();
    }
}

@Mapper
interface ExceptionWriteMapper extends BaseMapper<ExceptionWriteRow> {
}

@TableName("payroll_exception")
class ExceptionWriteRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payee_id")
    public String payeeId;

    @TableField("status")
    public String status;

    @TableField("period_type")
    public String periodType;

    @TableField("period_value")
    public String periodValue;

    @TableField("payload")
    public String payload;

    public ExceptionWriteRow() {
    }

    @Override
    public String payload() {
        return payload;
    }
}
