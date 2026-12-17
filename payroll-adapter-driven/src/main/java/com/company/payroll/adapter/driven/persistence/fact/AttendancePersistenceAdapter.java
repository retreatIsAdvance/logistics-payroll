package com.company.payroll.adapter.driven.persistence.fact;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.attendance.AttendanceRepository;
import com.company.payroll.domain.common.IdempotencyKey;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class AttendancePersistenceAdapter implements AttendanceRepository {

    private final AttendanceWriteMapper mapper;
    private final PayloadCodec codec;

    public AttendancePersistenceAdapter(AttendanceWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public AttendanceRecord save(AttendanceRecord record) {
        mapper.insertOrUpdate(new AttendanceWriteRow(record.key().asString(), record.payeeId(),
                record.date(), codec.write(record)));
        return record;
    }

    @Override
    public Optional<AttendanceRecord> findByKey(IdempotencyKey key) {
        return Optional.ofNullable(mapper.selectById(key.asString()))
                .map(row -> codec.read(row.payload, AttendanceRecord.class));
    }

    @Override
    public List<AttendanceRecord> findByDateBetween(LocalDate from, LocalDate to) {
        return readAll(mapper.selectList(Wrappers.<AttendanceWriteRow>query()
                .between("date", from, to)));
    }

    @Override
    public List<AttendanceRecord> findByPayeeIdAndDateBetween(String payeeId, LocalDate from, LocalDate to) {
        return readAll(mapper.selectList(Wrappers.<AttendanceWriteRow>query()
                .eq("payee_id", payeeId).between("date", from, to)));
    }

    @Override
    public List<AttendanceRecord> findAll() {
        return readAll(mapper.selectList(null));
    }

    private List<AttendanceRecord> readAll(List<AttendanceWriteRow> rows) {
        return rows.stream().map(row -> codec.read(row.payload, AttendanceRecord.class)).toList();
    }
}

@Mapper
interface AttendanceWriteMapper extends BaseMapper<AttendanceWriteRow> {
}

@TableName("attendance_record")
class AttendanceWriteRow implements PayloadRow {

    @TableId(value = "idempotency_key", type = IdType.INPUT)
    public String idempotencyKey;

    @TableField("payee_id")
    public String payeeId;

    @TableField("date")
    public LocalDate date;

    @TableField("payload")
    public String payload;

    public AttendanceWriteRow() {
    }

    public AttendanceWriteRow(String idempotencyKey, String payeeId, LocalDate date, String payload) {
        this.idempotencyKey = idempotencyKey;
        this.payeeId = payeeId;
        this.date = date;
        this.payload = payload;
    }

    @Override
    public String payload() {
        return payload;
    }
}
