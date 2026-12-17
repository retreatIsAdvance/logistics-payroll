package com.company.payroll.application;

import com.company.payroll.domain.allocation.AllocationRule;
import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.exception.ExceptionRecord;
import com.company.payroll.domain.exception.ExceptionStatus;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.paydetail.PayDetail;
import com.company.payroll.domain.scheme.PayScheme;
import com.company.payroll.domain.payee.Payee;
import com.company.payroll.domain.payrollrun.PayrollRun;
import com.company.payroll.domain.payslip.Payslip;
import com.company.payroll.domain.common.Period;
import com.company.payroll.domain.price.PriceRule;
import com.company.payroll.domain.team.Team;
import com.company.payroll.domain.tax.TaxSocial;
import com.company.payroll.domain.work.WorkRecord;
import com.company.payroll.domain.allocation.AllocationRuleRepository;
import com.company.payroll.domain.attendance.AttendanceRepository;
import com.company.payroll.domain.common.ClockPort;
import com.company.payroll.domain.exception.ExceptionRepository;
import com.company.payroll.domain.paydetail.PayDetailRepository;
import com.company.payroll.domain.scheme.PaySchemeRepository;
import com.company.payroll.domain.payee.PayeeRepository;
import com.company.payroll.domain.payrollrun.PayrollRunRepository;
import com.company.payroll.domain.payslip.PayslipRepository;
import com.company.payroll.domain.price.PriceRuleRepository;
import com.company.payroll.domain.team.TeamRepository;
import com.company.payroll.domain.tax.TaxSocialInputPort;
import com.company.payroll.domain.work.WorkRecordRepository;
import com.company.payroll.application.event.DomainEvents;
import com.company.payroll.application.event.OutboxEventRelay;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryRepositories {

    final Map<String, Payee> payeeMap = new LinkedHashMap<>();
    final Map<String, Team> teamMap = new LinkedHashMap<>();
    final Map<String, PayScheme> schemeMap = new LinkedHashMap<>();
    final Map<String, PriceRule> priceRuleMap = new LinkedHashMap<>();
    final Map<String, AllocationRule> allocationRuleMap = new LinkedHashMap<>();
    final Map<String, WorkRecord> workMap = new LinkedHashMap<>();
    final Map<String, AttendanceRecord> attendanceMap = new LinkedHashMap<>();
    final Map<String, PayrollRun> runMap = new LinkedHashMap<>();
    final Map<String, PayDetail> detailMap = new LinkedHashMap<>();
    final Map<String, Payslip> slipMap = new LinkedHashMap<>();
    final Map<String, ExceptionRecord> exceptionMap = new LinkedHashMap<>();
    final Map<String, TaxSocial> taxSocialMap = new LinkedHashMap<>();
    Instant now = Instant.parse("2026-12-14T00:00:00Z");

    public void setTaxSocial(String payeeId, Period period, String tax, String social) {
        taxSocialMap.put(payeeId + "|" + period.type() + "|" + period.value(),
                new TaxSocial(new BigDecimal(tax), new BigDecimal(social)));
    }

    public final PayeeRepository payeeRepo = new PayeeRepository() {
        @Override
        public Payee save(Payee payee) {
            payeeMap.put(payee.id(), payee);
            return payee;
        }

        @Override
        public Optional<Payee> findById(String id) {
            return Optional.ofNullable(payeeMap.get(id));
        }

        @Override
        public List<Payee> findAll() {
            return new ArrayList<>(payeeMap.values());
        }
    };

    public final TeamRepository teamRepo = new TeamRepository() {
        @Override
        public Team save(Team team) {
            teamMap.put(team.id(), team);
            return team;
        }

        @Override
        public Optional<Team> findById(String id) {
            return Optional.ofNullable(teamMap.get(id));
        }

        @Override
        public List<Team> findAll() {
            return new ArrayList<>(teamMap.values());
        }
    };

    public final PaySchemeRepository schemeRepo = new PaySchemeRepository() {
        @Override
        public PayScheme save(PayScheme scheme) {
            schemeMap.put(scheme.id(), scheme);
            return scheme;
        }

        @Override
        public Optional<PayScheme> findById(String id) {
            return Optional.ofNullable(schemeMap.get(id));
        }

        @Override
        public List<PayScheme> findAll() {
            return new ArrayList<>(schemeMap.values());
        }
    };

    public final PriceRuleRepository priceRuleRepo = new PriceRuleRepository() {
        @Override
        public PriceRule save(PriceRule rule) {
            priceRuleMap.put(rule.id(), rule);
            return rule;
        }

        @Override
        public Optional<PriceRule> findById(String id) {
            return Optional.ofNullable(priceRuleMap.get(id));
        }

        @Override
        public List<PriceRule> findAll() {
            return new ArrayList<>(priceRuleMap.values());
        }
    };

    public final AllocationRuleRepository allocationRuleRepo = new AllocationRuleRepository() {
        @Override
        public AllocationRule save(AllocationRule rule) {
            allocationRuleMap.put(rule.id(), rule);
            return rule;
        }

        @Override
        public Optional<AllocationRule> findById(String id) {
            return Optional.ofNullable(allocationRuleMap.get(id));
        }

        @Override
        public List<AllocationRule> findAll() {
            return new ArrayList<>(allocationRuleMap.values());
        }
    };

    public final WorkRecordRepository workRepo = new WorkRecordRepository() {
        @Override
        public WorkRecord save(WorkRecord record) {
            workMap.put(record.key().asString(), record);
            return record;
        }

        @Override
        public Optional<WorkRecord> findByKey(IdempotencyKey key) {
            return Optional.ofNullable(workMap.get(key.asString()));
        }

        @Override
        public List<WorkRecord> findByWorkDateBetween(LocalDate from, LocalDate to) {
            return workMap.values().stream()
                    .filter(w -> !w.workDate().isBefore(from) && !w.workDate().isAfter(to)).toList();
        }

        @Override
        public List<WorkRecord> findBySourceDocNo(String sourceDocNo) {
            return workMap.values().stream().filter(w -> w.sourceDocNo().equals(sourceDocNo)).toList();
        }

        @Override
        public List<WorkRecord> findAll() {
            return new ArrayList<>(workMap.values());
        }
    };

    public final AttendanceRepository attendanceRepo = new AttendanceRepository() {
        @Override
        public AttendanceRecord save(AttendanceRecord record) {
            attendanceMap.put(record.key().asString(), record);
            return record;
        }

        @Override
        public Optional<AttendanceRecord> findByKey(IdempotencyKey key) {
            return Optional.ofNullable(attendanceMap.get(key.asString()));
        }

        @Override
        public List<AttendanceRecord> findByDateBetween(LocalDate from, LocalDate to) {
            return attendanceMap.values().stream()
                    .filter(a -> !a.date().isBefore(from) && !a.date().isAfter(to)).toList();
        }

        @Override
        public List<AttendanceRecord> findByPayeeIdAndDateBetween(String payeeId, LocalDate from, LocalDate to) {
            return findByDateBetween(from, to).stream().filter(a -> a.payeeId().equals(payeeId)).toList();
        }

        @Override
        public List<AttendanceRecord> findAll() {
            return new ArrayList<>(attendanceMap.values());
        }
    };

    public final PayrollRunRepository runRepo = new PayrollRunRepository() {
        @Override
        public PayrollRun save(PayrollRun run) {
            runMap.put(run.id(), run);
            return run;
        }

        @Override
        public Optional<PayrollRun> findById(String id) {
            return Optional.ofNullable(runMap.get(id));
        }

        @Override
        public List<PayrollRun> findByPeriod(Period period) {
            return runMap.values().stream().filter(r -> r.period().equals(period)).toList();
        }

        @Override
        public List<PayrollRun> findAll() {
            return new ArrayList<>(runMap.values());
        }
    };

    public final PayDetailRepository detailRepo = new PayDetailRepository() {
        @Override
        public void saveAll(List<PayDetail> details) {
            details.forEach(d -> detailMap.put(d.id(), d));
        }

        @Override
        public List<PayDetail> findByRunIdAndRunVersion(String runId, int runVersion) {
            return detailMap.values().stream()
                    .filter(d -> d.runId().equals(runId) && d.runVersion() == runVersion).toList();
        }

        @Override
        public List<PayDetail> findBySourceRecordKey(String sourceRecordKey) {
            return detailMap.values().stream()
                    .filter(d -> d.sourceRecordKeys().contains(sourceRecordKey)).toList();
        }
    };

    public final PayslipRepository slipRepo = new PayslipRepository() {
        @Override
        public Payslip save(Payslip slip) {
            slipMap.put(slip.id(), slip);
            return slip;
        }

        @Override
        public Optional<Payslip> findById(String id) {
            return Optional.ofNullable(slipMap.get(id));
        }

        @Override
        public List<Payslip> findByRunIdAndRunVersion(String runId, int runVersion) {
            return slipMap.values().stream()
                    .filter(s -> s.runId().equals(runId) && s.runVersion() == runVersion).toList();
        }

        @Override
        public List<Payslip> findByPayeeIdAndPeriod(String payeeId, Period period) {
            return slipMap.values().stream()
                    .filter(s -> s.payeeId().equals(payeeId) && s.period().equals(period)).toList();
        }

        @Override
        public List<Payslip> findByPayeeId(String payeeId) {
            return slipMap.values().stream()
                    .filter(s -> s.payeeId().equals(payeeId)).toList();
        }
    };

    public final ExceptionRepository exceptionRepo = new ExceptionRepository() {
        @Override
        public ExceptionRecord save(ExceptionRecord record) {
            exceptionMap.put(record.id(), record);
            return record;
        }

        @Override
        public Optional<ExceptionRecord> findById(String id) {
            return Optional.ofNullable(exceptionMap.get(id));
        }

        @Override
        public List<ExceptionRecord> findByStatus(ExceptionStatus status) {
            return exceptionMap.values().stream().filter(e -> e.status() == status).toList();
        }

        @Override
        public List<ExceptionRecord> findByPayeeIdAndPeriod(String payeeId, Period period) {
            return exceptionMap.values().stream()
                    .filter(e -> e.payeeId().equals(payeeId) && e.period().equals(period)).toList();
        }

        @Override
        public List<ExceptionRecord> findAll() {
            return new ArrayList<>(exceptionMap.values());
        }
    };

    public final TaxSocialInputPort taxPort = new TaxSocialInputPort() {
        @Override
        public TaxSocial amounts(String payeeId, Period period) {
            return taxSocialMap.getOrDefault(payeeId + "|" + period.type() + "|" + period.value(), TaxSocial.zero());
        }

        @Override
        public void enter(String payeeId, Period period, BigDecimal tax, BigDecimal social) {
            taxSocialMap.put(payeeId + "|" + period.type() + "|" + period.value(),
                    new TaxSocial(tax, social));
        }
    };

    public final ClockPort clock = () -> now;

    public final RecordingDomainEventPublisher publisher = new RecordingDomainEventPublisher();

    public final InMemoryDomainEventOutbox outbox = new InMemoryDomainEventOutbox();

    public final OutboxEventRelay relay = new OutboxEventRelay(outbox, publisher, clock, 50);

    public final DomainEvents domainEvents = new DomainEvents(outbox, relay, clock);
}
