# 数据模型（原型版）

> 所属限界上下文：物流薪酬（Logistics Payroll）。本文件描述 v0.1 演示原型的存储落地方式；业务概念以 [model.md](model.md) 为准，领域层不感知存储细节。
> 当前策略：一个聚合对应一张表与一个适配器；表内只把查询/定位所需列显式落列，聚合整体以 JSON 载荷保存，由适配器负责领域对象与存储行之间的转换。

## 一、聚合与表映射

| 聚合 | 表名 | 查询键列 | 载荷列 | 适配器 |
|---|---|---|---|---|
| 计薪主体（Payee） | `payee` | `id` | `payload`（JSON） | `PayeePersistenceAdapter` |
| 班组（Team） | `team` | `id` | `payload`（JSON） | `TeamPersistenceAdapter` |
| 薪酬方案（PayScheme） | `pay_scheme` | `id` | `payload`（JSON） | `PaySchemePersistenceAdapter` |
| 单价规则（PriceRule） | `price_rule` | `id` | `payload`（JSON） | `PriceRulePersistenceAdapter` |
| 分摊规则（AllocationRule） | `allocation_rule` | `id` | `payload`（JSON） | `AllocationRulePersistenceAdapter` |
| 作业记录（WorkRecord） | `work_record` | `idempotencyKey`、`workDate`、`sourceDocNo`、`status` | `payload`（JSON） | `WorkRecordPersistenceAdapter` |
| 考勤记录（AttendanceRecord） | `attendance_record` | `idempotencyKey`、`payeeId`、`date` | `payload`（JSON） | `AttendancePersistenceAdapter` |
| 算薪批次（PayrollRun） | `payroll_run` | `id`、`periodType`、`periodValue` | `payload`（JSON） | `PayrollRunPersistenceAdapter` |
| 计价明细（PayDetail） | `pay_detail` | `id`、`runId`、`runVersion`、`payeeId`、`sourceRecordKeysJson` | `payload`（JSON） | `PayDetailPersistenceAdapter` |
| 工资单（Payslip） | `payslip` | `id`、`payeeId`、`periodType`、`periodValue`、`runId`、`runVersion` | `payload`（JSON） | `PayslipPersistenceAdapter` |
| 异常记录（ExceptionRecord） | `payroll_exception` | `id`、`payeeId`、`status`、`periodType`、`periodValue` | `payload`（JSON） | `ExceptionPersistenceAdapter` |

### 事件可靠投递表（跨聚合基础设施）

| 用途 | 表名 | 主键 / 约束 | 主要列 | 适配器 |
|---|---|---|---|---|
| 事务性发件箱 | `domain_event_outbox` | `id`（即事件 ID） | `eventName`、`eventType`、`status`（`PENDING`/`SENDING`/`SENT`/`DEAD`）、`attempts`、`occurredAt`、`createdAt`、`nextAttemptAt`、`leaseUntil`、`lastError`、`sentAt`、`payload`（JSON 信封） | `OutboxPersistenceAdapter` |
| 消费端幂等收件箱 | `processed_domain_event` | `id`（`consumer:eventId`） | `consumer`、`eventId`、`processedAt` | `DomainEventInboxAdapter` |

## 二、关键查询约束

- `work_record` 以幂等键字符串为主键，导入重复检查直接按主键读取；按作业日期区间与源单号查询由索引列支撑。状态列用于过滤已计价/已冲销记录。
- `attendance_record` 以幂等键字符串为主键，按计薪主体与日期区间查询。
- `pay_detail` 的 `sourceRecordKeysJson` 保存源记录键集合文本，用于按源记录键反查关联的计价明细；`runId` 与 `runVersion` 联合定位某次批次版本的明细。
- `payslip` 按 `payeeId` + 周期类型 + 周期值查询个人历史工资单，按 `runId` + `runVersion` 查询某批次版本工资单；工资单与计价明细的关联通过同批次同版本与计薪主体完成。
- `payroll_exception` 按状态（待处理/已处理）与个人周期查询异常队列。
- `payroll_run` 按周期查询批次列表，`id` 为批次标识，版本号保存在载荷内。
- `domain_event_outbox` 中继按 `status='PENDING'` 且 `nextAttemptAt <= now` 的顺序（`createdAt`、`id`）取批；领取用条件更新 `status='PENDING'` → `'SENDING'` + `leaseUntil`，租约过期（`leaseUntil < now`）的 `SENDING` 记录由其他实例回收；生产建议为 `(status, nextAttemptAt)` 建复合索引并按天清理 `SENT` 历史。
- `processed_domain_event` 以 `consumer:eventId` 主键保证同一消费者对同一事件只处理一次，重复消息插入或存在性检查后忽略。

## 三、存储实现说明

- 数据库为 H2 文件库（`jdbc:h2:file:./data/payroll`），表结构由 `payroll-bootstrap/src/main/resources/schema.sql` 显式定义（`CREATE TABLE IF NOT EXISTS`），启动时通过 `spring.sql.init.mode=always` 初始化；演示环境可删除数据目录重建。
- 载荷列使用 Jackson 序列化领域记录对象，时间类型注册 Java 时间模块；读取时忽略未知属性，以兼容派生访问器带来的历史差异。
- 领域对象保持纯 Java 不可变记录，不添加任何持久化注解，由适配器与同文件的包级私有 MyBatis-Plus 行模型（`*WriteRow`，`@TableName`/`@TableId`/`@TableField`）完成领域对象与存储行之间的双向转换，领域层零框架依赖由 ArchUnit 守护。
- 多组织模型沿用现有 11 张聚合表与 `schema.sql`，**不新增表或列**：组织与归属新字段保存在聚合载荷 JSON 内——`payee` / `team` / `work_record` / `attendance_record` / `pay_detail` 的 `organizationId`，`pay_scheme` 载荷内薪资项的 `attributionMode` / `attributionOrganizationId`，`payroll_run` 范围 `organizationIds`，`payslip` 载荷内的 `organizationSubtotals`。旧版 H2 演示数据（`siteId`/`siteIds` 字段、缺失组织/归属方式/组织小计的载荷）由启动组件 `LegacyPayloadMigration` 在装载演示数据前自动升级：租户字段重命名为组织字段、按计薪主体/班组补齐事实与明细组织、固定额/外部项补 `PRIMARY_ORGANIZATION` 归属方式、旧工资单补组织小计；迁移幂等，无法解析的损坏数据仍需删除 `./data/payroll` 重建或重新装载演示数据。

### 命令写路径（MyBatis-Plus）

- 11 个聚合写适配器、手工税额适配器、发件箱与收件箱适配器统一使用 `@Mapper extends BaseMapper<Row>`：按业务键 `selectById` 定位，聚合与税额保存用 `insertOrUpdate` 保持原 `save` upsert 语义，列表条件用 `Wrappers.query()` 按物理蛇形列过滤。
- 行模型的非主键列显式标注 `@TableField` 映射列名；发件箱的 `lease_until`/`sent_at`/`last_error` 使用 `FieldStrategy.ALWAYS`，保证更新时可清空为 `null`。
- 发件箱领取/租约回收/标记发送通过 `@Update` 条件 SQL 原子完成（`PENDING` → `SENDING` + 租约、过期 `SENDING` 回收、`SENDING` → `SENT`）；不可解析载荷置 `DEAD` 并记录截断后的错误信息；收件箱以 `consumer:eventId` 为主键，插入触发唯一键冲突（`DataIntegrityViolationException`）即视为重复。

### CQRS 查询侧（读路径）

- 查询不重建聚合：`Controller → XxxQueryService → XxxQueryDao` 直接查询返回 `XxxResponse` DTO（`application` 层定义接口，`adapter.driven.persistence` 提供 `PayrollQueryDaoMybatisPlus`、`SchemeAdminQueryDaoMybatisPlus`、`ExceptionQueryDaoMybatisPlus` 实现）。
- 查询实现使用 MyBatis-Plus `BaseMapper<Row>` + `QueryWrapper`：同文件的包级私有行模型以 `@TableName`/`@TableId`/`@TableField` 映射物理表与主键，`Wrappers.query().select("payload")` 按查询条件（`id`、`run_id`/`run_version`、`payee_id`、`status`、`idempotency_key` 等物理蛇形列）读取 `payload` 列，再经 `PayloadCodec` 反序列化为对应 Response DTO；不经过领域对象校验与仓储接口。
- 写路径由 MyBatis-Plus 写适配器负责（与查询路径共用同一数据源与聚合表，数据库结构分离与实例分离未启用）；若进入生产拆读模型表/读库，只替换查询适配器，命令路径与领域模型不变。

## 四、与生产级规范的差距与替代方案

以下为原型阶段有意识保留的简化，不作为业务规则契约的一部分；进入生产迭代时在适配器层替换，领域模型与用例不变：

| 简化点 | 当前原型做法 | 生产建议做法 |
|---|---|---|
| 聚合载荷存储 | 仅查询键落列，业务内容整体 JSON 载荷 | 按查询与报表需求逐步规范化为明细列或子表，保留版本快照的不可变语义 |
| 多租户隔离 | 无租户列，单库多组织演示（分拨/车队按组织标识逻辑隔离） | 每表补租户列与复合唯一约束，仓库查询按租户上下文过滤 |
| 审计字段 | 无创建时间/操作人/最后修改人等列 | 统一审计字段与审计日志，导入与规则维护记录操作人 |
| 乐观锁 | 无版本号列，依赖单线程演示与事务边界 | 聚合行增加版本号列并启用乐观锁，重算与确认并发时拒绝陈旧写入 |
| 查询过滤 | 原型数据量小，部分列表在内存中过滤 | 大表查询下推为数据库条件与分页，配合索引 |
| 主键与关联约束 | 以业务键字符串为主键，不建外键约束 | 引入代理主键与必要外键/唯一约束，跨聚合仍只按标识引用 |
| 表结构演进 | 启动执行 `schema.sql` 自动建表（`CREATE TABLE IF NOT EXISTS`） | 引入版本化迁移脚本并对生产库变更做评审 |
| 发件箱运维 | 已实现事务性发件箱、租约回收重试与消费端收件箱幂等；`SENT` 记录未清理、`DEAD` 记录仅存 `lastError` 无告警，无滞后/最大重试指标，无版本化迁移脚本 | 增加归档/清理任务、`DEAD` 死信告警与人工重放入口、发件箱积压与最老待发时长监控、最大重试阈值；把两张事件表纳入版本化迁移并补 `(status, nextAttemptAt)` 索引 |
| 消费端业务副作用事务 | demo 审计监听仅记录内存清单与日志，收件箱占位与监听执行未绑定同一事务 | 业务消费者将收件箱占位与本地业务副作用放在同一本地事务（或按业务唯一键幂等），失败整批回滚后由消息重投 |

## 五、数据维护约定

- 表结构或查询键列变化时，同步更新本文件与对应适配器，并跑持久化往返测试与全量测试。
- 新增聚合时沿用「一个聚合一个适配器一张表」的边界；若选择规范化落表，先在本文件记录设计再实现。
- 本文件只描述存储落地，不承载业务规则；业务规则编号与验证用例见 [rules.md](rules.md)。
