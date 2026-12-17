package com.company.payroll.adapter.driven.persistence.scheme;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.scheme.PaySchemeRepository;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PaySchemePersistenceAdapter implements PaySchemeRepository {

    private final PaySchemeWriteMapper mapper;
    private final PayloadCodec codec;

    public PaySchemePersistenceAdapter(PaySchemeWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public PayScheme save(PayScheme scheme) {
        mapper.insertOrUpdate(new PaySchemeWriteRow(scheme.id(), codec.write(scheme)));
        return scheme;
    }

    @Override
    public Optional<PayScheme> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(row -> codec.read(row.payload, PayScheme.class));
    }

    @Override
    public List<PayScheme> findAll() {
        return mapper.selectList(null).stream().map(row -> codec.read(row.payload, PayScheme.class)).toList();
    }
}

@Mapper
interface PaySchemeWriteMapper extends BaseMapper<PaySchemeWriteRow> {
}

@TableName("pay_scheme")
class PaySchemeWriteRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    public PaySchemeWriteRow() {
    }

    public PaySchemeWriteRow(String id, String payload) {
        this.id = id;
        this.payload = payload;
    }

    @Override
    public String payload() {
        return payload;
    }
}
