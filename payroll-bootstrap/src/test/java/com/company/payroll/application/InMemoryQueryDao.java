package com.company.payroll.application;

import com.company.payroll.application.exception.ExceptionQueryDao;
import com.company.payroll.application.exception.ExceptionResponse;
import com.company.payroll.application.payroll.query.AttendanceSourceResponse;
import com.company.payroll.application.payroll.query.PayDetailResponse;
import com.company.payroll.application.payroll.query.PayrollQueryDao;
import com.company.payroll.application.payroll.query.PayrollRunResponse;
import com.company.payroll.application.payroll.query.PayslipResponse;
import com.company.payroll.application.payroll.query.WorkSourceResponse;
import com.company.payroll.application.scheme.query.allocation.AllocationRuleResponse;
import com.company.payroll.application.scheme.query.scheme.PaySchemeResponse;
import com.company.payroll.application.party.PayeeResponse;
import com.company.payroll.application.scheme.query.price.PriceRuleResponse;
import com.company.payroll.application.scheme.query.SchemeAdminQueryDao;
import com.company.payroll.application.party.TeamResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InMemoryQueryDao implements PayrollQueryDao, SchemeAdminQueryDao, ExceptionQueryDao {

    private final InMemoryRepositories db;

    public InMemoryQueryDao(InMemoryRepositories db) {
        this.db = db;
    }

    @Override
    public List<PayrollRunResponse> findRuns() {
        return db.runMap.values().stream().map(PayrollRunResponse::from).toList();
    }

    @Override
    public Optional<PayrollRunResponse> findRun(String id) {
        return Optional.ofNullable(db.runMap.get(id)).map(PayrollRunResponse::from);
    }

    @Override
    public List<PayDetailResponse> findDetails(String runId, int runVersion) {
        return db.detailMap.values().stream()
                .filter(d -> d.runId().equals(runId) && d.runVersion() == runVersion)
                .map(PayDetailResponse::from).toList();
    }

    @Override
    public Optional<PayslipResponse> findPayslip(String id) {
        return Optional.ofNullable(db.slipMap.get(id)).map(PayslipResponse::from);
    }

    @Override
    public List<PayslipResponse> findPayslipsByRun(String runId, int runVersion) {
        return db.slipMap.values().stream()
                .filter(s -> s.runId().equals(runId) && s.runVersion() == runVersion)
                .map(PayslipResponse::from).toList();
    }

    @Override
    public List<PayDetailResponse> findDetailsByPayee(String runId, int runVersion, String payeeId) {
        return db.detailMap.values().stream()
                .filter(d -> d.runId().equals(runId) && d.runVersion() == runVersion
                        && d.payeeId().equals(payeeId))
                .map(PayDetailResponse::from).toList();
    }

    @Override
    public List<PayslipResponse> findPayslipsByPayee(String payeeId) {
        return db.slipMap.values().stream()
                .filter(s -> s.payeeId().equals(payeeId))
                .map(PayslipResponse::from).toList();
    }

    @Override
    public Optional<WorkSourceResponse> findWorkSource(String idempotencyKey) {
        return Optional.ofNullable(db.workMap.get(idempotencyKey)).map(WorkSourceResponse::from);
    }

    @Override
    public Optional<AttendanceSourceResponse> findAttendanceSource(String idempotencyKey) {
        return Optional.ofNullable(db.attendanceMap.get(idempotencyKey)).map(AttendanceSourceResponse::from);
    }

    @Override
    public List<PayeeResponse> findPayees() {
        return db.payeeMap.values().stream().map(PayeeResponse::from).toList();
    }

    @Override
    public List<TeamResponse> findTeams() {
        return db.teamMap.values().stream().map(TeamResponse::from).toList();
    }

    @Override
    public List<PaySchemeResponse> findSchemes() {
        return db.schemeMap.values().stream().map(PaySchemeResponse::from).toList();
    }

    @Override
    public List<PriceRuleResponse> findPriceRules() {
        return db.priceRuleMap.values().stream().map(PriceRuleResponse::from).toList();
    }

    @Override
    public List<AllocationRuleResponse> findAllocationRules() {
        return db.allocationRuleMap.values().stream().map(AllocationRuleResponse::from).toList();
    }

    @Override
    public Optional<PaySchemeResponse> findScheme(String id) {
        return Optional.ofNullable(db.schemeMap.get(id)).map(PaySchemeResponse::from);
    }

    @Override
    public Optional<PriceRuleResponse> findPriceRule(String id) {
        return Optional.ofNullable(db.priceRuleMap.get(id)).map(PriceRuleResponse::from);
    }

    @Override
    public List<ExceptionResponse> findAll() {
        return db.exceptionMap.values().stream().map(ExceptionResponse::from).toList();
    }

    @Override
    public List<ExceptionResponse> findByStatus(String status) {
        List<ExceptionResponse> result = new ArrayList<>();
        db.exceptionMap.values().stream()
                .filter(e -> e.status().name().equals(status))
                .map(ExceptionResponse::from)
                .forEach(result::add);
        return result;
    }
}
