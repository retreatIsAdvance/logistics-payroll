package com.company.payroll.adapter.driven.persistence.party;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.payee.PayeeRepository;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PayeePersistenceAdapter implements PayeeRepository {

    private final PayeeWriteMapper mapper;
    private final PayloadCodec codec;

    public PayeePersistenceAdapter(PayeeWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public Payee save(Payee payee) {
        mapper.insertOrUpdate(new PayeeWriteRow(payee.id(), codec.write(payee)));
        return payee;
    }

    @Override
    public Optional<Payee> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(row -> codec.read(row.payload, Payee.class));
    }

    @Override
    public List<Payee> findAll() {
        return mapper.selectList(null).stream().map(row -> codec.read(row.payload, Payee.class)).toList();
    }
}

@Mapper
interface PayeeWriteMapper extends BaseMapper<PayeeWriteRow> {
}

@TableName("payee")
class PayeeWriteRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    public PayeeWriteRow() {
    }

    public PayeeWriteRow(String id, String payload) {
        this.id = id;
        this.payload = payload;
    }

    @Override
    public String payload() {
        return payload;
    }
}
