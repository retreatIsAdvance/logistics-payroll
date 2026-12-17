package com.company.payroll.adapter.driven.persistence.payroll;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.paydetail.PayDetail;
import com.company.payroll.domain.paydetail.PayDetailRepository;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PayDetailPersistenceAdapter implements PayDetailRepository {

    private final PayDetailWriteMapper mapper;
    private final PayloadCodec codec;

    public PayDetailPersistenceAdapter(PayDetailWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public void saveAll(List<PayDetail> details) {
        for (PayDetail detail : details) {
            PayDetailWriteRow row = new PayDetailWriteRow();
            row.id = detail.id();
            row.runId = detail.runId();
            row.runVersion = detail.runVersion();
            row.payeeId = detail.payeeId();
            row.sourceRecordKeysJson = codec.write(detail.sourceRecordKeys());
            row.payload = codec.write(detail);
            mapper.insertOrUpdate(row);
        }
    }

    @Override
    public List<PayDetail> findByRunIdAndRunVersion(String runId, int runVersion) {
        return readAll(mapper.selectList(Wrappers.<PayDetailWriteRow>query()
                .eq("run_id", runId).eq("run_version", runVersion)));
    }

    @Override
    public List<PayDetail> findBySourceRecordKey(String sourceRecordKey) {
        return readAll(mapper.selectList(Wrappers.<PayDetailWriteRow>query()
                .like("source_record_keys_json", sourceRecordKey)));
    }

    private List<PayDetail> readAll(List<PayDetailWriteRow> rows) {
        return rows.stream().map(row -> codec.read(row.payload, PayDetail.class)).toList();
    }
}

@Mapper
interface PayDetailWriteMapper extends BaseMapper<PayDetailWriteRow> {
}

@TableName("pay_detail")
class PayDetailWriteRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("run_id")
    public String runId;

    @TableField("run_version")
    public int runVersion;

    @TableField("payee_id")
    public String payeeId;

    @TableField("source_record_keys_json")
    public String sourceRecordKeysJson;

    @TableField("payload")
    public String payload;

    public PayDetailWriteRow() {
    }

    @Override
    public String payload() {
        return payload;
    }
}
