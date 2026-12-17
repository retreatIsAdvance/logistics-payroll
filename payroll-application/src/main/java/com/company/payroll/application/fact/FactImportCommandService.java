package com.company.payroll.application.fact;

import com.company.payroll.domain.attendance.AttendanceRecord;
import com.company.payroll.domain.attendance.AttendanceRepository;
import com.company.payroll.domain.common.DomainException;
import com.company.payroll.domain.common.IdempotencyKey;
import com.company.payroll.domain.common.ImportResult;
import com.company.payroll.domain.exception.ExceptionType;
import com.company.payroll.domain.work.FactStatus;
import com.company.payroll.domain.work.event.WorkRecordImported;
import com.company.payroll.domain.work.event.WorkRecordReversed;
import com.company.payroll.domain.attendance.event.AttendanceImported;
import com.company.payroll.application.event.DomainEvents;
import com.company.payroll.domain.work.WorkRecord;
import com.company.payroll.domain.work.WorkRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 事实导入命令服务：编排作业/考勤记录的幂等查重、归属存在性校验与冲销；领域事件「作业记录已导入」「考勤记录已导入」「作业已冲销」触发点。
 */
@Service
public class FactImportCommandService {

    private final WorkRecordRepository workRepo;
    private final AttendanceRepository attendanceRepo;
    private final OwnershipExistenceChecker ownershipChecker;
    private final DomainEvents events;

    public FactImportCommandService(WorkRecordRepository workRepo, AttendanceRepository attendanceRepo,
                                    OwnershipExistenceChecker ownershipChecker, DomainEvents events) {
        this.workRepo = workRepo;
        this.attendanceRepo = attendanceRepo;
        this.ownershipChecker = ownershipChecker;
        this.events = events;
    }

    @Transactional
    /** 批量导入作业记录：逐条查重、校验归属、处理冲销并保存已校验记录，失败行收集为拒收明细。 */
    public ImportResultResponse importWork(ImportWorkRequest request) {
        int accepted = 0;
        List<ImportResult.Rejected> rejected = new ArrayList<>();
        for (WorkRecord record : request.records()) {
            try {
                importOneWork(record);
                accepted++;
            } catch (DomainException e) {
                rejected.add(new ImportResult.Rejected(record.key().asString(), e.getMessage()));
            }
        }
        return ImportResultResponse.from(new ImportResult(accepted, rejected));
    }

    private void importOneWork(WorkRecord record) {
        if (workRepo.findByKey(record.key()).isPresent()) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "重复导入，拒收");
        }
        record.validateForImport();
        ownershipChecker.requireExists(record);
        if (record.isReversal()) {
            reverseOriginal(record);
        }
        WorkRecord saved = workRepo.save(record.withStatus(FactStatus.VALIDATED));
        // 领域事件：作业记录已导入
        events.publish(new WorkRecordImported(events.now(), saved.key().asString(), saved.organizationId(), saved.workDate(),
                saved.quantity(), saved.unit(), saved.status()));
    }

    private void reverseOriginal(WorkRecord record) {
        WorkRecord original = workRepo.findByKey(IdempotencyKey.parse(record.reversalOf()))
                .orElseThrow(() -> new DomainException(ExceptionType.IMPORT_VALIDATION,
                        "冲销指向的原记录不存在: " + record.reversalOf()));
        if (original.status() == FactStatus.REVERSED) {
            throw new DomainException(ExceptionType.IMPORT_VALIDATION, "原记录已冲销，不可重复冲销");
        }
        record.requireReversalReason();
        workRepo.save(original.withStatus(FactStatus.REVERSED));
        // 领域事件：作业已冲销
        events.publish(new WorkRecordReversed(events.now(), original.key().asString(),
                record.key().asString(), record.correctionReason()));
    }

    @Transactional
    /** 批量导入考勤记录：逐条查重、校验主体存在与必填后保存，失败行收集为拒收明细。 */
    public ImportResultResponse importAttendance(ImportAttendanceRequest request) {
        int accepted = 0;
        List<ImportResult.Rejected> rejected = new ArrayList<>();
        for (AttendanceRecord record : request.records()) {
            try {
                if (attendanceRepo.findByKey(record.key()).isPresent()) {
                    throw new DomainException(ExceptionType.IMPORT_VALIDATION, "重复导入，拒收");
                }
                ownershipChecker.requirePayeeExists(record.payeeId());
                record.validateForImport();
                AttendanceRecord saved = attendanceRepo.save(record);
                // 领域事件：考勤记录已导入
                events.publish(new AttendanceImported(events.now(), saved.key().asString(), saved.organizationId(), saved.payeeId(),
                        saved.date(), saved.status()));
                accepted++;
            } catch (DomainException e) {
                rejected.add(new ImportResult.Rejected(record.key().asString(), e.getMessage()));
            }
        }
        return ImportResultResponse.from(new ImportResult(accepted, rejected));
    }

}
