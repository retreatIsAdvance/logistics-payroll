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
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.payslip.PayslipRepository;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PayslipPersistenceAdapter implements PayslipRepository {

    private final PayslipWriteMapper mapper;
    private final PayloadCodec codec;

    public PayslipPersistenceAdapter(PayslipWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public Payslip save(Payslip slip) {
        PayslipWriteRow row = new PayslipWriteRow();
        row.id = slip.id();
        row.payeeId = slip.payeeId();
        row.periodType = slip.period().type().name();
        row.periodValue = slip.period().value();
        row.runId = slip.runId();
        row.runVersion = slip.runVersion();
        row.payload = codec.write(slip);
        mapper.insertOrUpdate(row);
        return slip;
    }

    @Override
    public Optional<Payslip> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(row -> codec.read(row.payload, Payslip.class));
    }

    @Override
    public List<Payslip> findByRunIdAndRunVersion(String runId, int runVersion) {
        return readAll(mapper.selectList(Wrappers.<PayslipWriteRow>query()
                .eq("run_id", runId).eq("run_version", runVersion)));
    }

    @Override
    public List<Payslip> findByPayeeIdAndPeriod(String payeeId, Period period) {
        return readAll(mapper.selectList(Wrappers.<PayslipWriteRow>query()
                .eq("payee_id", payeeId)
                .eq("period_type", period.type().name())
                .eq("period_value", period.value())));
    }

    @Override
    public List<Payslip> findByPayeeId(String payeeId) {
        return readAll(mapper.selectList(Wrappers.<PayslipWriteRow>query().eq("payee_id", payeeId)));
    }

    private List<Payslip> readAll(List<PayslipWriteRow> rows) {
        return rows.stream().map(row -> codec.read(row.payload, Payslip.class)).toList();
    }
}

@Mapper
interface PayslipWriteMapper extends BaseMapper<PayslipWriteRow> {
}

@TableName("payslip")
class PayslipWriteRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payee_id")
    public String payeeId;

    @TableField("period_type")
    public String periodType;

    @TableField("period_value")
    public String periodValue;

    @TableField("run_id")
    public String runId;

    @TableField("run_version")
    public int runVersion;

    @TableField("payload")
    public String payload;

    public PayslipWriteRow() {
    }

    @Override
    public String payload() {
        return payload;
    }
}
