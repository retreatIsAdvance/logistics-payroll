架构形式：layered-cqrs
模块结构：multi-maven
<!-- 可选值：
     架构形式：layered（分层：只强制分层与分包）| layered-cqrs（CQRS，默认推荐：分层 + 命令/查询分离）
     模块结构：single-module（单模块，默认）| multi-maven（父 pom + 多个 Maven 子模块）
     两行键值分别由 scripts/ddd_check.py 的 ARCH-005 / MOD-001 校验；
     --init --arch layered|layered-cqrs --module-layout single-module|multi-maven 会自动改写这两行。 -->

# 架构设计

> 本文件显式声明架构形式、模块结构与 CQRS 层面，是 Phase 2 架构设计与 `ddd_check.py` 门禁（ARCH-005/006/007、CQRS-001/002/003、MOD-001/002/003、PKG-001）的依据。
> 架构形式、模块结构、CQRS 层面或分包约定变化时，同步更新本文件并在 `log.md` 记录理由。

## 一、架构形式与模块结构

- 当前架构形式：`layered-cqrs`（以头部键值为准；`layered` | `layered-cqrs`，默认推荐 `layered-cqrs`）。
- 当前模块结构：`multi-maven`（以头部键值为准；`single-module` | `multi-maven`，默认 `single-module`）。
- 选择理由：
  - `layered-cqrs`：本项目查询读多写少、页面与 REST 查询需要直接返回快照 DTO；命令走聚合与领域模型，查询走 `XxxQueryService` → `XxxQueryDao` 以 MyBatis-Plus 直接查询载荷列返回 DTO，不重建聚合。
  - `multi-maven`：用 Maven 模块在编译期强制分层依赖方向，`domain` 模块零框架依赖可被 POM 与门禁双重验证；应用层、适配器、启动与资源边界清晰，便于多团队并行与后续生产化替换适配器。
- `layered` 仅强制分层与分包（`ARCH-006`/`ARCH-007`），CQRS-001/002/003 跳过；`single-module` 时 `MOD-002/003` 跳过。可在需要时按 `references/06-architecture-profiles.md` 渐进调整。

| 模块结构 | 说明 | 强制门禁 |
|---|---|---|
| `single-module`（默认） | 单 Maven 工程/单模块，按包分层分包 | `ARCH-001`～`ARCH-007` + CQRS（视架构形式）；`MOD-002/003` SKIP |
| `multi-maven` | 父 pom（`packaging=pom`）声明 ≥2 个子模块，按层拆模块，Maven 依赖方向与包边界一致 | 上述规则 + `MOD-001/002/003`（扫描各模块源码，校验 pom 结构与模块依赖方向） |

### 模块划分（当前 5 模块）

| Maven 模块 | 角色 / 职责 | 允许依赖的内部模块 |
|---|---|---|
| `payroll-domain` | 纯 Java 领域层：聚合/值对象/领域服务/Repository 接口/端口（`com.company.payroll.domain.*`） | 无（零编译/运行外部依赖） |
| `payroll-application` | 应用层：`XxxCommandService`/`XxxQueryService`、独立 Request/Response DTO、Assembler、`XxxQueryDao` 接口（`com.company.payroll.application.*`） | `payroll-domain`；仅应用框架（`spring-context`、`spring-tx`） |
| `payroll-adapter-driven` | 被动适配器：MyBatis-Plus 持久化适配器与查询实现（按业务模块分子包 `persistence.payroll/party/scheme/fact/exception`，事件发件箱与收件箱适配器在 `persistence.outbox`，`PayloadCodec` 在 `persistence` 根包）、税费网关、领域事件发布适配器（`event`：本地 Spring 事件默认；`payroll.events.transport=rabbitmq` 时切换为 RabbitMQ 持久化消息与消费桥接）、共享 JSON 读写组件（`support.JsonSupport`，统一 Jackson 配置供两个编解码器复用）（`com.company.payroll.adapter.driven.*`） | `payroll-domain`、`payroll-application` |
| `payroll-adapter-driving` | 主动适配器：REST/页面控制器（`web` 根包 6 个控制器 + `PayeeNames`，表单在 `web.form`，标签/异常处理在 `web.support`）、Excel 导入解析（`com.company.payroll.adapter.driving.*`） | `payroll-domain`、`payroll-application`（不依赖 driven） |
| `payroll-bootstrap` | 启动入口 `PayrollApplication`、`common.config` 装配与演示数据、`application.yml`/模板/静态资源、全量测试与打包插件 | 以上全部模块 |

> 模块命名含层级角色（`-domain` / `-application` / `-adapter-driven` / `-adapter-driving` / `-bootstrap`）；`MOD-003` 据此校验 Maven 依赖方向，`domain`/`common` 模块不得声明编译/运行外部依赖。拆模块只移动目录与 pom，Java 包名保持不变；全部测试统一放在 `payroll-bootstrap/src/test/java`，避免测试夹具与 domain 形成 reactor 循环依赖，ArchUnit 由 bootstrap 聚合依赖扫描全工程类。

## 二、CQRS 四个层面

| 层面 | 是否启用 | 说明 |
|------|----------|------|
| 代码结构分离（命令处理与查询处理分开实现） | 是（必选） | 命令走聚合与领域模型；查询走 `Controller → QueryService → QueryDao` 直接查询返回 DTO（MyBatis-Plus），不重建聚合 |
| 应用服务分离（`XxxCommandService` / `XxxQueryService`） | 是 | `PayrollRunCommandService`/`PayrollRunQueryService`、`PayslipCommandService`/`PayslipQueryService`、`SchemeAdminCommandService`/`SchemeAdminQueryService`、`FactImportCommandService`、`ExceptionCommandService`/`ExceptionQueryService`、`TaxCommandService`/`TaxQueryService` |
| 数据库结构分离（读模型/物化视图/反规范化表） | 否 | 原型共用聚合表，查询侧以 MyBatis-Plus `BaseMapper` + `QueryWrapper` 读取载荷列映射为 Response DTO；进入生产迭代按查询复杂度再拆读模型 |
| 数据库实例分离（读写库分离/独立数据库） | 否 | 演示原型单库，规模与并发不需要读写分离 |

> 后三项渐进启用、按需组合（2^3 种组合）；未启用的层面不要提前引入复杂度，启用时同步更新本表。

## 三、分层与分包约定

### 1. 分层与依赖方向

| 层 | 包路径 | 所属模块 | 职责 | 允许依赖 |
|---|---|---|---|---|
| 主动适配器 | `adapter.driving` | `payroll-adapter-driving` | `restful`（REST）、`web`（Thymeleaf 页面）、`importer`（Excel 解析）：参数绑定、调用应用服务、返回 Response，不写业务规则 | domain、application、common |
| 应用层 | `application.<module>` | `payroll-application` | `XxxCommandService` 编排写用例并持有 `@Transactional`；`XxxQueryService` 经 `XxxQueryDao` 查询并返回 Response；独立 `XxxRequest` / `XxxResponse` DTO 与 `XxxAssembler`；按用例族再分子包（`payroll.run/payslip/query`、`scheme.command/command.price/command.allocation/query*`、`party`） | domain、common |
| 领域层 | `domain.<module>` | `payroll-domain` | 聚合根与子实体、值对象、领域服务、`XxxRepository` 接口、税务端口与时钟端口；按聚合根分包（`payrollrun`/`payslip`/`paydetail` 等），聚合内内聚概念再分（`scheme.item`） | common（纯 Java，零框架依赖） |
| 被动适配器 | `adapter.driven` | `payroll-adapter-driven` | `persistence`：`XxxPersistenceAdapter` / MyBatis-Plus 行模型（`*WriteRow`，`@TableName`/`@TableId`/`@TableField`）与 `@Mapper BaseMapper`、`XxxQueryDaoMybatisPlus`（`BaseMapper` + `QueryWrapper`）、`PayloadCodec`/`PayloadRow`，按业务模块分 `payroll/party/scheme/fact/exception`；`gateway.tax`：手工税额适配器；`support.JsonSupport`：共享 Jackson 配置与读写 | domain、application（仅查询 DTO/接口）、common |
| 公共支撑 | `common.config` | `payroll-bootstrap` | Spring 装配（`AppConfig` 时钟 bean）、演示数据装载（`DemoDataLoader`）；资源文件与启动入口同在 bootstrap | domain、application |

硬约束（由 `ARCH-001`、`ARCH-006` 检查）：
- 只能外层依赖内层；`domain` 不依赖 `application`/`adapter`/SQL/持久化框架（沿用 `ARCH-001`），POM 层面由 `MOD-003` 同时守护。
- `adapter/` 下的文件必须位于 `adapter/driving/` 或 `adapter/driven/` 子路径。
- `application` 下的 import 不得出现 `.adapter.`。
- `adapter/driving` 下的文件不得 import `.adapter.driven.`，也不得 import 或引用 `*Repository`（Controller 不得绕过应用层直连仓库）。

### 2. 分包约定

- **单包体量硬约束（`PKG-001`）**：主源码单包类文件数 ≤9（`package-info.java` 与测试源码不计）；超过时按业务内聚再分子包，不机械按类建包。拆分路径：
  - `domain`：按聚合根分 `payee`、`team`、`scheme`、`price`、`allocation`、`work`、`attendance`、`payrollrun`、`payslip`、`paydetail`、`exception`、`tax`；聚合内内聚概念再分 `domain.scheme.item`（`PayItem`/`CalcMethod`/`ItemCategory`/`QuantitySource`/`ProcessFilter`/`ExternalKey`），聚合根与仓库接口留主包；`domain.common`（Period/Shift/IdempotencyKey 等值对象）与 `domain.service`（计价、分摊、方案解析、对账、工资单装配领域服务）。
  - `application`：命令按用例族与 CQRS 拆分——`application.payroll.run`（跑批命令服务 + Request + 加载器/存储/上下文/处理器协作者）、`.model`（`PayrollFacts`/`PayrollRuleCatalog`）、`.payslip`（确认命令服务 + Request）、`.query`（`PayrollRunQueryService`/`PayslipQueryService`/`PayrollQueryDao` 与查询 Response）；`application.scheme`（`SchemeAdminCommandService` + 同包 `SchemeAdminAssembler`）、`.command` / `.command.price` / `.command.allocation`（命令 Request DTO）、`.query`（`SchemeAdminQueryService`/`SchemeAdminQueryDao`/`RuleVersionResponse`）、`.query.scheme` / `.query.price` / `.query.allocation`（查询 Response）；`application.party`（计薪主体/班组命令服务与 DTO）。
  - `adapter.driven.persistence`：根包保留 `PayloadCodec` 与 `PayloadRow`；按业务模块分 `.payroll`（跑批/工资单/明细适配器 + `PayrollQueryDaoMybatisPlus`）、`.party`、`.scheme`（含 `SchemeAdminQueryDaoMybatisPlus`）、`.fact`、`.exception`（含 `ExceptionQueryDaoMybatisPlus`）；写路径与查询路径均使用同文件的包级私有 MyBatis-Plus 行模型（`@TableName`/`@TableId`/`@TableField`）与 `@Mapper extends BaseMapper<Row>` 接口，由启动自动扫描注册；聚合写适配器用 `insertOrUpdate` 保持 upsert 语义，发件箱在自定义 `@Update` 中原子领取/回收租约并用 `FieldStrategy.ALWAYS` 清理可空列，收件箱捕获唯一键冲突返回重复；`adapter.driven.gateway.tax`：税率/社保外部传入读取与录入（MyBatis-Plus 行映射）。`adapter.driven.support.JsonSupport`：唯一 Jackson `ObjectMapper` 配置（JavaTimeModule、ISO 日期、忽略未知字段、浮点按 BigDecimal 读取），`PayloadCodec` 与 `DomainEventJsonCodec` 注入委托并保留各自高层语义与异常消息。
  - `adapter.driving`：`restful`（REST 控制器）、`importer`（Excel 解析）、`web`（Thymeleaf 页面：根包 6 个控制器 + 包级私有 `PayeeNames`，`.form` 表单 record，`.support` `WebLabels`/`WebExceptionHandler`）。
  - `common.config`：`AppConfig` 时钟 bean、`DemoDataLoader` 演示数据装载；`application.yml`、`templates/`、`static/` 与 `PayrollApplication` 同在 `payroll-bootstrap`。
- **最小 public 面**：包级私有协作者与调用方保持同包（`SchemeAdminAssembler` 与 `SchemeAdminCommandService`、`PayeeNames` 与页面控制器、`PayrollRunContext`/`PayrollRunProcessor` 与跑批命令服务），不因拆包把内部细节改 public；子包不得反向依赖父包内部细节。

### 3. Repository 与查询约定

- 命令写路径：`Controller → XxxCommandService → 聚合根/领域服务 → XxxRepository.save()`；`XxxRepository` 接口在 `domain`，实现（MyBatis-Plus 适配器）在 `adapter.driven.persistence`（`ARCH-002`）。
- 查询读路径：`Controller → XxxQueryService → XxxQueryDao` 直接查询返回 DTO（`XxxResponse`），**不重建聚合、不引用 Repository**；查询服务与 QueryDao 由 `HexagonalBoundaryTest` 额外守护不依赖领域 `*Repository`。
- 每个功能独立的 Request / Response DTO，不复用一个类服务多个用例（`ARCH-007`）；`XxxQueryDaoMybatisPlus` 实现包含 MyBatis-Plus 直接查询（`CQRS-003`；门禁同时接受原生 `select ... from`）。

### 4. 领域事件传输与事务性发件箱

- 端口与同事务写入：领域/应用层只依赖发件箱端口 `application.event.DomainEventOutbox` 与发布端口 `domain.event.DomainEventPublisher`；`DomainEvents.publish` 生成全局唯一 `eventId`，在与业务相同的本地事务中调用 `outbox.append(eventId, event)` 写入 `domain_event_outbox`，业务回滚则事件一并回滚；活动事务提交后通过 `AfterCommitOutboxDispatch` 触发中继，无事务时写入后立即触发中继。
- 中继可靠投递：`OutboxEventRelay.dispatchPending`（`@Scheduled`，独立 `REQUIRES_NEW` 事务）按批领取到期记录：`OutboxPersistenceAdapter` 先回收租约过期的 `SENDING` 记录（中继实例崩溃后由其他实例接手），再对 `PENDING` 记录执行条件更新（`status='PENDING'` → `SENDING` + 60 秒租约）原子领取，多副本并发只有一个实例能领取成功；投递成功调用 `markSent` 置 `SENT`；发布端口异常被捕获后 `reschedule` 置回 `PENDING`、递增 `attempts` 并按指数退避（1s 起，上限 300s）设置 `nextAttemptAt`，保留 `lastError` 供排查；损坏载荷记录置 `DEAD` 防止毒消息死循环。业务提交与事件投递由此达到最终一致（至少一次投递，无 XA/2PC）。
- 传输可切换：发布端口实现由配置 `payroll.events.transport` 选择，默认 `local`（单实例/开发），`rabbitmq`（多副本/跨实例）：
  - `local`：`LocalDomainEventPublisher` 转交 Spring 本地事件广播，供本实例订阅监听器消费。
  - `rabbitmq`：`RabbitDomainEventPublisher` 将事件编码为 JSON 信封（`eventId`/`eventName`/`eventType`/`occurredAt`/`payload`，持久化投递）发到主题交换机 `payroll.events.exchange`（默认 `payroll.domain-events`，路由键为事件名），消息 ID 复用发件箱 `eventId`（重试不改变幂等键）；`RabbitDomainEventConfig` 声明持久化交换机/队列（`payroll.events.queue`）与全事件绑定；`RabbitDomainEventConsumer` 消费队列，先向收件箱登记“消费者 + 事件 ID”，首次才解码转发为本地 Spring 事件，重复投递忽略。
- 消费端幂等：`application.event.DomainEventInbox` 端口由 `DomainEventInboxAdapter` 落 `processed_domain_event`（主键 `consumer:eventId`，唯一约束），重复消息不会再次触发订阅方；业务消费者应把收件箱占位与业务副作用放在同一本地事务（demo 审计监听只记录日志）。
- 多副本语义与边界：共享队列为同组竞争消费（每条事件集群内只处理一次），广播到全部实例需为每个实例/消费者组使用独立队列；投递语义是至少一次，消费端必须幂等；发件箱清理归档、积压与最大重试监控、死信告警列入生产差距（见 `db.md`）。切换 Kafka/RocketMQ 只需新增 `DomainEventPublisher` 适配器与消费者桥接，不改领域事件与用例服务。

### 5. 主动适配器 `restful` 与 `web` 的差异

- 共同点：两者都在 `adapter.driving`，依赖方向相同（只依赖 `application`/`domain`，不依赖 `adapter.driven` 与 `*Repository`），都是薄适配器——做参数绑定、调用应用服务、返回结果，不写业务规则、不开启事务、不直接访问存储；同一用例能力可以同时具备 REST 与页面两套入口。
- `restful`：面向程序/API 集成，使用 `@RestController`，路径前缀 `/api/...`，返回 JSON（Response 对象/列表/`ResponseEntity`），成功与失败通过 HTTP 状态码和 `ApiExceptionHandler` 的 JSON 错误体表达；没有服务端模板与页面状态，适合外部系统、网关与自动化脚本调用。
- `web`：面向人操作的页面，使用 `@Controller`，路径如 `/`、`/rules`、`/import`、`/runs`、`/payslips`、`/exceptions`、`/events`，返回 Thymeleaf 视图名并向 `Model` 填充展示数据（列表、下拉项、`PayeeNames` 名称映射等）；表单提交使用 `web.form` 的 record 绑定，更新后通过 `RedirectAttributes` 做 POST-Redirect-GET 与 flash 提示，标签与页面异常由 `web.support`（`WebLabels`/`WebExceptionHandler`）处理，模板与静态资源位于 `payroll-bootstrap` 的 `resources`。
- 分包边界：`restful` 不引用 `web` 的 form/support 与模板，`web` 不直接拼装 REST JSON；两者复用同一应用层 `QueryService`/`CommandService` 与 Request/Response DTO，业务规则只实现一次。事件页面由 `web` 的 `EventPageController` 与 `HomeController` 读取 `DomainEventQueryService` 读模型展示，`restful` 不承担页面渲染。
- 测试分工：`RestApiSmokeTest` 断言 JSON 字段、路径与状态码；`WebUiTest` 断言 HTML 片段、重定向与模板渲染；ArchUnit 共同约束两者不触碰 Repository 与被动适配器。

## 四、决策记录

| 时间 | 决策 | 理由 | 影响范围 |
|------|------|------|----------|
| 2026-12-15 | 从 `layered` 意图调整为 `layered-cqrs`：命令/查询服务分离，查询经 QueryDao 直接 SQL | 对齐 CQRS 分包与分层原则；查询不重建聚合，控制器变薄 | 全部 application / adapter / test 包 |
| 2026-12-15 | 读写共用聚合表，暂不拆读模型表与库实例 | 原型数据量小；先固定代码结构分离与应用服务分离 | `db.md` 第三节存储说明 |
| 2026-12-15 | 模块结构从 `single-module` 调整为 `multi-maven`：拆为 `payroll-domain`、`payroll-application`、`payroll-adapter-driven`、`payroll-adapter-driving`、`payroll-bootstrap` 五个 Maven 模块；包名不变，测试与资源统一归属 bootstrap | 用编译期依赖方向守住分层与领域零框架依赖；不引入 test-support 避免与 domain 形成 reactor 循环依赖；验证 skill 同时支持单模块与多 Maven 两种模块结构 | 根 pom、各子模块 pom、源码/资源/测试目录；门禁 MOD-001/002/003 |
| 2026-12-15 | 代码形状治理：应用服务按聚合/用例族拆分（`PartyAdminCommandService` 承接计薪主体与班组），计薪编排拆为加载器/规则目录/存储/运行上下文/处理器协作者；Web 入参改用表单 record；演示数据拆为 `DemoDataSeeder` 与 seed record；领域内长计算拆方法对象与上下文 record | 控制方法与构造器长度（≤20 行，建议 ≤10）与参数数量（≤4），降低认知负担；拆分只动结构，业务规则归属与事务边界保持不变 | 应用层 `payroll`/`scheme`、适配器 `web`/`restful`、启动配置 `common.config`；对应 skill `SHAPE-001`/`SHAPE-002` |
| 2026-12-16 | 包组织细化（新增门禁 `PKG-001` 单包主源码类文件 ≤9）：领域 `payroll` 拆为 `payrollrun`/`payslip`/`paydetail`，`scheme` 抽 `scheme.item`；应用层 `payroll` 拆 `run`/`model`/`payslip`/`query`，`scheme` 拆 `command`/`command.price`/`command.allocation`/`query`/`query.scheme`/`query.price`/`query.allocation`，计薪主体与班组归 `party`；持久化按业务模块分 `payroll`/`party`/`scheme`/`fact`/`exception`；Web 抽 `form`/`support` | 单包类过多超出约 5–9 的认知负载；按聚合根、用例族、命令查询与协议职责细分，保持包级私有协作者同包与分层/依赖方向不变 | 全部模块源码与测试包路径；`ddd_check.py` 新增 `PKG-001` 门禁；`architecture.md`/`model.md`/`README`/`log` 同步 |
| 2026-12-16 | 领域事件页面展示与主动适配器差异：新增事件读模型 `DomainEventQueryService` 与 `web` 的 `/events` 页面、首页最近事件；`architecture.md` 明确 `restful`（JSON/HTTP API，给程序）与 `web`（Thymeleaf 页面/POST-Redirect-GET，给人）共用应用服务但输出与交互方式不同 | 让领域事件流转在页面可直接观察验证；避免把页面逻辑与 REST API 混在同一控制器或让页面直连查询存储 | `payroll-application/event`、`payroll-adapter-driving/web`（`EventPageController`/`HomeController`）、`payroll-bootstrap` 模板与 `DomainEventAuditListener`；`WebUiTest`/`DomainEventQueryServiceTest` |
| 2026-12-16 | 领域事件引入事务性发件箱与幂等消费：`DomainEvents` 同事务写 `DomainEventOutbox`（`domain_event_outbox`），`OutboxEventRelay` 在提交后与定时任务领取并投递，失败指数退避重试、租约过期回收、原子条件领取防多副本重复发送；`DomainEventPublisher.publish(eventId, event)` 传递稳定事件 ID，RabbitMQ 消息 ID 与重试复用同一 ID；`RabbitDomainEventConsumer` 经 `DomainEventInbox`（`processed_domain_event`）按消费者 + 事件 ID 幂等去重 | “事务提交成功但机器宕机或 MQ 异常”会丢事件；发件箱与业务同事务保证不丢，重试与租约保证最终送达，至少一次语义由消费端幂等收敛，不引入 XA/2PC | `payroll-application/event`（发件箱/中继/收件箱端口）、`payroll-domain` 发布端口签名、`payroll-adapter-driven/persistence/outbox` 与 `event` 适配器；新增中继重试/租约回收/事务集成测试 |
| 2026-12-16 | 领域事件传输可切换 MQ 与事务提交后发布：`DomainEventPublisher` 端口按配置 `payroll.events.transport` 选择 `LocalDomainEventPublisher`（默认）或 `RabbitDomainEventPublisher`（RabbitMQ 持久化 JSON 信封、主题交换机 + 队列 + 消费桥接 `RabbitDomainEventConsumer`）；`DomainEvents` 在事务内注册 `TransactionSynchronization#afterCommit` 提交后发布 | 生产通常多副本部署，本地 Spring 事件只通知本实例；端口/适配器分离使切换 MQ 只动配置与被动适配器，领域模型与用例不变；事务提交后发布避免回滚幽灵事件，持久化消息与 eventId 信封支撑跨实例消费与幂等去重 | `payroll-application/event`、`payroll-adapter-driven/event`（+ `spring-boot-starter-amqp`）、`application.yml`；新增编解码/发布/消费/事务后发布/传输选择与 RabbitMQ 上下文测试 |
| 2026-12-16 | 领域事件抽取为领域模型并真实发布/消费：新增 `domain.event.DomainEvent` 契约与 `DomainEventPublisher` 发布端口；22 条完成时事件落为 `domain.<模块>.event` 下不可变 record；应用层 `DomainEvents`（时钟 + 发布）与各 `*CommandService`/`PayrollRunProcessor` 在状态变更/保存成功后发布；被动适配器 `SpringDomainEventPublisher`（后更名为 `LocalDomainEventPublisher`）转交 Spring 事件广播，启动模块 `DomainEventAuditListener` 订阅记录并输出日志；新增 `DomainEventFlowTest` 与 `DemoDataLoaderTest` 监听断言验证事件被发布与消费。关键聚合/领域服务/应用服务方法按需补 Javadoc（不复述代码，不设全量方法注释门禁） | 领域事件不能只停留在注释与文档，需成为可发布、可订阅的领域模型；方法注释按用户要求按需覆盖重要方法，避免机械注释负担 | `payroll-domain` 事件子包、`payroll-application` 事件发射与发布点、`payroll-adapter-driven` 事件适配器、`payroll-bootstrap` 审计监听与测试；`model.md`/`glossary.md` 同步 |
| 2026-12-16 | 领域事件建模与代码注释规范：`model.md` 新增「领域事件」章节（22 条完成时事件：触发命令/执行者、触发时机与代码位置、携带业务信息、关注方），并明确无订阅方时不预建事件类；领域层全部类型与 `*CommandService`/`*QueryService` 增加类级业务 Javadoc，应用服务事件触发点加 `// 领域事件：……` 注释；skill 新增门禁 `DOC-008` 与 `COMMENT-001` | 事件风暴产出必须落到模型可评审、可追溯，避免只停留在便利贴；代码注释解释业务含义/不变式/为什么，并用统一事件名关联模型与实现 | `model.md`、`glossary.md`、`payroll-domain` 全部主源码、应用层命令/查询服务与跑批协作者；`ddd_check.py` 新增 DOC-008/COMMENT-001 |
| 2026-12-16 | 查询侧 QueryDao 由 JDBC `JdbcTemplate` 改为 MyBatis-Plus：`PayrollQueryDaoMybatisPlus`/`SchemeAdminQueryDaoMybatisPlus`/`ExceptionQueryDaoMybatisPlus` 使用 `BaseMapper<Row>` + `QueryWrapper` 读取 `payload` 列；包级私有行模型与 `@Mapper` 接口同文件声明，`PayloadRow` 统一取载荷；写路径与 outbox 本次未改；skill `CQRS-003` 同步接受原生 SQL 或 MyBatis-Plus `BaseMapper`/Wrapper 直接查询 | 查询侧统一用 MyBatis-Plus 显式列查询，避免原生 SQL 字符串拼接并保留「查询不重建聚合、不触仓库」边界；MyBatis-Plus 与既有写路径/H2 共存，不引入宽泛扫描以免误注册旧适配器 DAO | `payroll-adapter-driven/pom.xml`、根 pom、`persistence.*QueryDaoMybatisPlus`、`PayloadRow`；`docs/ddd/db.md`/`architecture.md`/`README`/`log.md` 与 skill 门禁/文档 |
| 2026-12-16 | JSON 编解码复用：新增 `adapter.driven.support.JsonSupport` 持有唯一配置好的 `ObjectMapper`（JavaTimeModule、ISO 日期、忽略未知字段、浮点按 BigDecimal 读取），对外提供 `write`/`read`；`PayloadCodec` 与 `DomainEventJsonCodec` 改为构造注入并委托，保留各自的业务语义、类型白名单与异常消息 | 原先两个编解码器各自 `new ObjectMapper()` 配置重复且易漂移；统一底层 JSON 配置避免一边启用精度/容错另一边遗漏，同时不让领域事件信封与持久化载荷语义被混成一个万能编解码器 | `adapter.driven.support`、`persistence.PayloadCodec`、`event.DomainEventJsonCodec` 与直接实例化它们的测试；新增 `JsonSupportTest` |
| 2026-12-16 | 写路径与基础设施持久化统一为 MyBatis-Plus：11 个聚合写适配器、手工税额适配器、发件箱与收件箱适配器改用 `BaseMapper` + 包级私有 `*WriteRow` 行模型（`@TableName`/`@TableId`/`@TableField`）；移除旧 ORM 依赖与隐式建表配置，新增 `schema.sql` 显式建表并由 `spring.sql.init.mode=always` 初始化；领域纯度规则补充禁止 `com.baomidou..` 与 `org.apache.ibatis..` | 统一持久层技术栈与映射方式，去掉实体注解与隐式建表依赖，读写路径都由 MyBatis-Plus 显式映射且共用同一数据源；显式 `schema.sql` 让表结构可评审、可纳入后续迁移脚本，领域层保持零持久化框架依赖 | `payroll-adapter-driven` 全部写/发件箱适配器与 `gateway.tax`、两个模块 pom、`application.yml`、`schema.sql`、测试属性、`HexagonalBoundaryTest`；`db.md`/`README`/`WORKLOG`/`log.md` 同步 |
