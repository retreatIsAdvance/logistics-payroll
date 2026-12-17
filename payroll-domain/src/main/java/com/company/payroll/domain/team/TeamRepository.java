package com.company.payroll.domain.team;


import java.util.List;
import java.util.Optional;

/**
 * 班组仓库接口（领域层定义，持久化实现由被动适配器提供）。
 */
public interface TeamRepository {
    Team save(Team team);

    Optional<Team> findById(String id);

    List<Team> findAll();
}
