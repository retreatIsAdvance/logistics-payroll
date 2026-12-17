package com.company.payroll.adapter.driven.persistence.exception;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.application.exception.ExceptionQueryDao;
import com.company.payroll.application.exception.ExceptionResponse;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ExceptionQueryDaoMybatisPlus implements ExceptionQueryDao {

    private final PayrollExceptionQueryMapper exceptions;
    private final PayloadCodec codec;

    public ExceptionQueryDaoMybatisPlus(PayrollExceptionQueryMapper exceptions, PayloadCodec codec) {
        this.exceptions = exceptions;
        this.codec = codec;
    }

    @Override
    public List<ExceptionResponse> findAll() {
        return readAll(exceptions.selectList(Wrappers.<PayrollExceptionRow>query().select("payload")));
    }

    @Override
    public List<ExceptionResponse> findByStatus(String status) {
        QueryWrapper<PayrollExceptionRow> query = Wrappers.<PayrollExceptionRow>query()
                .select("payload").eq("status", status);
        return readAll(exceptions.selectList(query));
    }

    private List<ExceptionResponse> readAll(List<PayrollExceptionRow> rows) {
        return rows.stream().map(PayloadRow::payload).map(p -> codec.read(p, ExceptionResponse.class)).toList();
    }
}

@Mapper
interface PayrollExceptionQueryMapper extends BaseMapper<PayrollExceptionRow> {
}

@TableName("payroll_exception")
class PayrollExceptionRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}
