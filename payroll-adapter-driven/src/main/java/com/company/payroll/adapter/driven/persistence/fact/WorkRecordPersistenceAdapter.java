package com.company.payroll.adapter.driven.persistence.fact;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.work.WorkRecord;
import com.company.payroll.domain.work.WorkRecordRepository;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class WorkRecordPersistenceAdapter implements WorkRecordRepository {

    private final WorkRecordWriteMapper mapper;
    private final PayloadCodec codec;

    public WorkRecordPersistenceAdapter(WorkRecordWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public WorkRecord save(WorkRecord record) {
        WorkRecordWriteRow row = new WorkRecordWriteRow();
        row.idempotencyKey = record.key().asString();
        row.workDate = record.workDate();
        row.sourceDocNo = record.sourceDocNo();
        row.status = record.status().name();
        row.payload = codec.write(record);
        mapper.insertOrUpdate(row);
        return record;
    }

    @Override
    public Optional<WorkRecord> findByKey(IdempotencyKey key) {
        return Optional.ofNullable(mapper.selectById(key.asString()))
                .map(row -> codec.read(row.payload, WorkRecord.class));
    }

    @Override
    public List<WorkRecord> findByWorkDateBetween(LocalDate from, LocalDate to) {
        return readAll(mapper.selectList(Wrappers.<WorkRecordWriteRow>query()
                .between("work_date", from, to)));
    }

    @Override
    public List<WorkRecord> findBySourceDocNo(String sourceDocNo) {
        return readAll(mapper.selectList(Wrappers.<WorkRecordWriteRow>query()
                .eq("source_doc_no", sourceDocNo)));
    }

    @Override
    public List<WorkRecord> findAll() {
        return readAll(mapper.selectList(null));
    }

    private List<WorkRecord> readAll(List<WorkRecordWriteRow> rows) {
        return rows.stream().map(row -> codec.read(row.payload, WorkRecord.class)).toList();
    }
}

@Mapper
interface WorkRecordWriteMapper extends BaseMapper<WorkRecordWriteRow> {
}

@TableName("work_record")
class WorkRecordWriteRow implements PayloadRow {

    @TableId(value = "idempotency_key", type = IdType.INPUT)
    public String idempotencyKey;

    @TableField("work_date")
    public LocalDate workDate;

    @TableField("source_doc_no")
    public String sourceDocNo;

    @TableField("status")
    public String status;

    @TableField("payload")
    public String payload;

    public WorkRecordWriteRow() {
    }

    @Override
    public String payload() {
        return payload;
    }
}
