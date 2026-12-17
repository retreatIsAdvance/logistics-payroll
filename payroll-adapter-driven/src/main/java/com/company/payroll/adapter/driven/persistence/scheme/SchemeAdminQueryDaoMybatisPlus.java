package com.company.payroll.adapter.driven.persistence.scheme;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.application.party.PayeeResponse;
import com.company.payroll.application.party.TeamResponse;
import com.company.payroll.application.scheme.query.SchemeAdminQueryDao;
import com.company.payroll.application.scheme.query.allocation.AllocationRuleResponse;
import com.company.payroll.application.scheme.query.price.PriceRuleResponse;
import com.company.payroll.application.scheme.query.scheme.PaySchemeResponse;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class SchemeAdminQueryDaoMybatisPlus implements SchemeAdminQueryDao {

    private final SchemeAdminQueryMappers mappers;
    private final PayloadCodec codec;

    public SchemeAdminQueryDaoMybatisPlus(SchemeAdminQueryMappers mappers, PayloadCodec codec) {
        this.mappers = mappers;
        this.codec = codec;
    }

    @Override
    public List<PayeeResponse> findPayees() {
        return readAll(mappers.payees()
                .selectList(Wrappers.<PayeeRow>query().select("payload")), PayeeResponse.class);
    }

    @Override
    public List<TeamResponse> findTeams() {
        return readAll(mappers.teams()
                .selectList(Wrappers.<TeamRow>query().select("payload")), TeamResponse.class);
    }

    @Override
    public List<PaySchemeResponse> findSchemes() {
        return readAll(mappers.schemes()
                .selectList(Wrappers.<PaySchemeRow>query().select("payload")), PaySchemeResponse.class);
    }

    @Override
    public List<PriceRuleResponse> findPriceRules() {
        return readAll(mappers.priceRules()
                .selectList(Wrappers.<PriceRuleRow>query().select("payload")), PriceRuleResponse.class);
    }

    @Override
    public List<AllocationRuleResponse> findAllocationRules() {
        return readAll(mappers.allocationRules()
                .selectList(Wrappers.<AllocationRuleRow>query().select("payload")), AllocationRuleResponse.class);
    }

    @Override
    public Optional<PaySchemeResponse> findScheme(String id) {
        QueryWrapper<PaySchemeRow> query = Wrappers.<PaySchemeRow>query().select("payload").eq("id", id);
        return readOne(mappers.schemes().selectOne(query), PaySchemeResponse.class);
    }

    @Override
    public Optional<PriceRuleResponse> findPriceRule(String id) {
        QueryWrapper<PriceRuleRow> query = Wrappers.<PriceRuleRow>query().select("payload").eq("id", id);
        return readOne(mappers.priceRules().selectOne(query), PriceRuleResponse.class);
    }

    private <T> List<T> readAll(List<? extends PayloadRow> rows, Class<T> type) {
        return rows.stream().map(PayloadRow::payload).map(p -> codec.read(p, type)).toList();
    }

    private <T> Optional<T> readOne(PayloadRow row, Class<T> type) {
        return Optional.ofNullable(row).map(PayloadRow::payload).map(p -> codec.read(p, type));
    }
}

@Component
record SchemeAdminQueryMappers(PayeeQueryMapper payees, TeamQueryMapper teams,
                               PaySchemeQueryMapper schemes, PriceRuleQueryMapper priceRules,
                               AllocationRuleQueryMapper allocationRules) {
}

@Mapper
interface PayeeQueryMapper extends BaseMapper<PayeeRow> {
}

@Mapper
interface TeamQueryMapper extends BaseMapper<TeamRow> {
}

@Mapper
interface PaySchemeQueryMapper extends BaseMapper<PaySchemeRow> {
}

@Mapper
interface PriceRuleQueryMapper extends BaseMapper<PriceRuleRow> {
}

@Mapper
interface AllocationRuleQueryMapper extends BaseMapper<AllocationRuleRow> {
}

@TableName("payee")
class PayeeRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}

@TableName("team")
class TeamRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}

@TableName("pay_scheme")
class PaySchemeRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}

@TableName("price_rule")
class PriceRuleRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}

@TableName("allocation_rule")
class AllocationRuleRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    @Override
    public String payload() {
        return payload;
    }
}
