package com.company.payroll.application.party;

import com.company.payroll.domain.payee.EmploymentType;
import com.company.payroll.domain.payee.Payee;

import java.time.LocalDate;

public record PayeeResponse(String id, String name, EmploymentType employmentType, String position,
                            String organizationId, String teamId, LocalDate hireDate, LocalDate leaveDate) {

    public static PayeeResponse from(Payee p) {
        return new PayeeResponse(p.id(), p.name(), p.employmentType(), p.position(), p.organizationId(), p.teamId(),
                p.hireDate(), p.leaveDate());
    }
}
