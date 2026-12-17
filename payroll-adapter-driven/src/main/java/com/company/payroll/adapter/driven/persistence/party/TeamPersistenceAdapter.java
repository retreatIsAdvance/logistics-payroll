package com.company.payroll.adapter.driven.persistence.party;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.payroll.adapter.driven.persistence.PayloadCodec;
import com.company.payroll.adapter.driven.persistence.PayloadRow;
import com.company.payroll.domain.team.Team;
import com.company.payroll.domain.team.TeamRepository;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TeamPersistenceAdapter implements TeamRepository {

    private final TeamWriteMapper mapper;
    private final PayloadCodec codec;

    public TeamPersistenceAdapter(TeamWriteMapper mapper, PayloadCodec codec) {
        this.mapper = mapper;
        this.codec = codec;
    }

    @Override
    public Team save(Team team) {
        mapper.insertOrUpdate(new TeamWriteRow(team.id(), codec.write(team)));
        return team;
    }

    @Override
    public Optional<Team> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(row -> codec.read(row.payload, Team.class));
    }

    @Override
    public List<Team> findAll() {
        return mapper.selectList(null).stream().map(row -> codec.read(row.payload, Team.class)).toList();
    }
}

@Mapper
interface TeamWriteMapper extends BaseMapper<TeamWriteRow> {
}

@TableName("team")
class TeamWriteRow implements PayloadRow {

    @TableId(value = "id", type = IdType.INPUT)
    public String id;

    @TableField("payload")
    public String payload;

    public TeamWriteRow() {
    }

    public TeamWriteRow(String id, String payload) {
        this.id = id;
        this.payload = payload;
    }

    @Override
    public String payload() {
        return payload;
    }
}
