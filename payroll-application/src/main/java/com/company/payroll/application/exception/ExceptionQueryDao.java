package com.company.payroll.application.exception;

import java.util.List;

public interface ExceptionQueryDao {

    List<ExceptionResponse> findAll();

    List<ExceptionResponse> findByStatus(String status);
}
