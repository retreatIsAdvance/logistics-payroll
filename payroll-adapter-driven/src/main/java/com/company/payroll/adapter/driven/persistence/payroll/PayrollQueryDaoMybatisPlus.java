package com.company.payroll.adapter.driven.persistence.payroll;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.application.payroll.query.AttendanceSourceResponse;
import com.company.payroll.application.payroll.query.PayDetailResponse;
import com.company.payroll.application.payroll.query.PayrollQueryDao;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.application.payroll.query.WorkSourceResponse;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PayrollQueryDaoMybatisPlus implements PayrollQueryDao {

    private final PayrollQueryMappers mappers;
    private final PayloadCodec codec;

    public PayrollQueryDaoMybatisPlus(PayrollQueryMappers mappers, PayloadCodec codec) {
        this.mappers = mappers;
        this.codec = codec;
    }

    @Override
    public List<PayrollRunResponse> findRuns() {
        QueryWrapper<PayrollRunRow> query = Wrappers.<PayrollRunRow>query().select("payload");
        return readAll(mappers.runs().selectList(query), PayrollRunResponse.class);
    }

    @Override
    public Optional<PayrollRunResponse> findRun(String id) {
        QueryWrapper<PayrollRunRow> query = Wrappers.<PayrollRunRow>query().select("payload").eq("id", id);
        return readOne(mappers.runs().selectOne(query), PayrollRunResponse.class);
    }

    @Override
    public List<PayDetailResponse> findDetails(String runId, int runVersion) {
        QueryWrapper<PayDetailRow> query = Wrappers.<PayDetailRow>query().select("payload")
                .eq("run_id", runId).eq("run_version", runVersion);
        return readAll(mappers.details().selectList(query), PayDetailResponse.class);
    }

    @Override
    public Optional<PayslipResponse> findPayslip(String id) {
        QueryWrapper<PayslipRow> query = Wrappers.<PayslipRow>query().select("payload").eq("id", id);
        return readOne(mappers.payslips().selectOne(query), PayslipResponse.class);
    }

    @Override
    public List<PayslipResponse> findPayslipsByRun(String runId, int runVersion) {
        QueryWrapper<PayslipRow> query = Wrappers.<PayslipRow>query().select("payload")
                .eq("run_id", runId).eq("run_version", runVersion);
        return readAll(mappers.payslips().selectList(query), PayslipResponse.class);
    }

    @Override
    public List<PayDetailResponse> findDetailsByPayee(String runId, int runVersion, String payeeId) {
        QueryWrapper<PayDetailRow> query = Wrappers.<PayDetailRow>query().select("payload")
                .eq("run_id", runId).eq("run_version", runVersion).eq("payee_id", payeeId);
        return readAll(mappers.details().selectList(query), PayDetailResponse.class);
    }

    @Override
    public List<PayslipResponse> findPayslipsByPayee(String payeeId) {
        QueryWrapper<PayslipRow> query = Wrappers.<PayslipRow>query().select("payload").eq("payee_id", payeeId);
        return readAll(mappers.payslips().selectList(query), PayslipResponse.class);
    }

    @Override
    public Optional<WorkSourceResponse> findWorkSource(String idempotencyKey) {
        QueryWrapper<WorkRecordRow> query = Wrappers.<WorkRecordRow>query().select("payload")
                .eq("idempotency_key", idempotencyKey);
        return readOne(mappers.works().selectOne(query), WorkSourceResponse.class);
    }

    @Override
    public Optional<AttendanceSourceResponse> findAttendanceSource(String idempotencyKey) {
        QueryWrapper<AttendanceRecordRow> query = Wrappers.<AttendanceRecordRow>query().select("payload")
                .eq("idempotency_key", idempotencyKey);
        return readOne(mappers.attendances().selectOne(query), AttendanceSourceResponse.class);
    }

    private <T> List<T> readAll(List<? extends PayloadRow> rows, Class<T> type) {
        return rows.stream().map(PayloadRow::payload).map(p -> codec.read(p, type)).toList();
    }

    private <T> Optional<T> readOne(PayloadRow row, Class<T> type) {
        return Optional.ofNullable(row).map(PayloadRow::payload).map(p -> codec.read(p, type));
    }
}

@Component
record PayrollQueryMappers(PayrollRunQueryMapper runs, PayDetailQueryMapper details,
                           PayslipQueryMapper payslips, WorkRecordQueryMapper works,
                           AttendanceRecordQueryMapper attendances) {
}

@Mapper
interface PayrollRunQueryMapper extends BaseMapper<PayrollRunRow> {
}

@Mapper
interface PayDetailQueryMapper extends BaseMapper<PayDetailRow> {
}

@Mapper
interface PayslipQueryMapper extends BaseMapper<PayslipRow> {
}

@Mapper
interface WorkRecordQueryMapper extends BaseMapper<WorkRecordRow> {
}

@Mapper
interface AttendanceRecordQueryMapper extends BaseMapper<AttendanceRecordRow> {
}

@TableName("payroll_run")
class PayrollRunRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}

@TableName("pay_detail")
class PayDetailRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}

@TableName("payslip")
class PayslipRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}

@TableName("work_record")
class WorkRecordRow implements PayloadRow {

    @TableId(value = "idempotency_key", type = IdType.INPUT)
    public String idempotencyKey;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}

@TableName("attendance_record")
class AttendanceRecordRow implements PayloadRow {

    @TableId(value = "idempotency_key", type = IdType.INPUT)
    public String idempotencyKey;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}
