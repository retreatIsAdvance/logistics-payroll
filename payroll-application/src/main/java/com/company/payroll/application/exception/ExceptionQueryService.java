package com.company.payroll.application.exception;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 异常查询服务：直接经 ExceptionQueryDao 读取异常视图，不重建聚合。
 */
@Service
public class ExceptionQueryService {

    private final ExceptionQueryDao queryDao;

    public ExceptionQueryService(ExceptionQueryDao queryDao) {
        this.queryDao = queryDao;
    }

    public List<ExceptionResponse> open() {
        return queryDao.findByStatus("OPEN");
    }

    public List<ExceptionResponse> all() {
        return queryDao.findAll();
    }

    public List<ExceptionResponse> byStatus(String status) {
        return status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)
                ? all()
                : queryDao.findByStatus(status.toUpperCase());
    }
}
