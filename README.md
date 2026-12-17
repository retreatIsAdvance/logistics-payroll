# 物流薪酬系统 · DDD 演示项目

面向物流分拨操作工与司机的通用算薪演示项目：上游作业/考勤事实 → 可配置薪酬方案计价 → 可追溯工资单。  
用于展示领域驱动设计在真实业务复杂度下的落地方式，包括聚合建模、统一语言、业务规则契约、六边形架构、CQRS 读写分离、事务性发件箱与多 Maven 模块依赖治理。

> 演示声明：仓库内人员、工号、组织、方案与金额均为虚构数据，仅用于功能与技术演示；不可直接用于真实发薪。上线前需替换存储、认证、上游数据源与税务计算实现，并补充权限与审计控制。

## 功能概览

- **多组织算薪**：分拨与车队平级，操作工归分拨、司机归车队；同一司机同月跨车队时按实际作业所在车队匹配方案。
- **可配置方案**：薪酬方案支持草稿/发布/复制新版本，单价规则按生效日期分段；固定额与外部项支持按天数拆分、归主组织、归指定组织动态配置。
- **跑批与重算**：支持按周期与组织（如按车队）分别跑批，结果汇总到个人工资单并展示组织小计；确认后工资单锁定，纠错通过冲销 + 更正进入调整项。
- **可追溯钻取**：工资单 → 薪资项汇总/组织小计 → 计价明细（规则版本快照）→ 源作业/考勤记录。
- **领域事件**：事务性发件箱 + 至少一次投递 + 消费端幂等；事件传输可切换本地 Spring 事件或 RabbitMQ。
- **导入与异常**：作业/考勤 Excel 导入（幂等键拒重、冲销纠错）、对账异常与方案失败人工处理队列。

六边形架构 + CQRS（`layered-cqrs`）+ 多 Maven 模块（`multi-maven`）：领域核心为独立纯 Java 模块零框架依赖（POM 依赖方向与 ArchUnit 双重守护）；命令走聚合与领域模型，查询经 `QueryService → QueryDao` 以 MyBatis-Plus 直接查询载荷列返回 DTO（不重建聚合）；适配器全部可替换。

## 文档索引

- 设计方案：`docs/design/prototype-design.md`
- 领域词汇表：`docs/ddd/glossary.md`（根目录 `CONTEXT.md` 为迁移指针）
- DDD 产物：`docs/ddd/`（`architecture.md` 架构声明、`model.md` 领域模型、`rules.md` 业务规则契约、`db.md` 数据模型、`log.md` 阶段门禁与决策日志）
- 架构图（八页，可编辑）：`物流薪酬-领域模型与架构.drawio`（领域模型 / 分层与 CQRS 架构 / 领域事件与可靠投递 / 计价流水线 / 事件风暴 / 领域模型（聚合与不变量） / 上下文映射 / 跨上下文映射模型）
- 工作日志：`WORKLOG.md`；变更记录：`CHANGELOG.md`；贡献指南：`CONTRIBUTING.md`

## 环境要求

- JDK 17
- Maven 3.9+

根目录 `./build.sh` 会自动选择 JDK17 与可用 Maven（优先 `MAVEN_BIN`，其次 `PATH` 中的 `mvn`，再次常见本机安装路径）；也可自行设置 `JAVA_HOME` 后直接运行 `mvn`。

## 快速开始

```bash
# 打包并启动（首次会下载 Maven 依赖）
./build.sh -q -DskipTests package
java -jar payroll-bootstrap/target/payroll-bootstrap-0.1.0-SNAPSHOT.jar

# 或安装各模块后以 spring-boot:run 启动
./build.sh -pl payroll-bootstrap -am -DskipTests install
./build.sh -f payroll-bootstrap/pom.xml spring-boot:run
```

打开 <http://localhost:8080>。首次启动自动加载演示数据（2026-11 月结批次已确认、日结批次草稿、12 月纠错事实已导入）。

- 数据库：H2 文件库 `./data/payroll`（删除该目录即重置演示数据；旧版演示库启动时自动升级到多组织模型）；控制台 `/h2-console`（JDBC URL `jdbc:h2:file:./data/payroll`，用户 `sa`，空密码）。
- 关闭演示数据：`--payroll.demo-data=false`。
- 跑测试：`./build.sh test`；完整校验：`./build.sh -q clean verify`（测试位于 `payroll-bootstrap/src/test`）。
- DDD 门禁（可选，需安装配套 Skill `ddd-development`）：`python3 ~/.qoder/skills/ddd-development/scripts/ddd_check.py --root . --phase all`；`--init . --arch layered-cqrs --module-layout multi-maven` 可初始化缺失模板。

## 页面

| 页面 | 路径 | 用途 |
|---|---|---|
| 首页 | `/` | 导航、演示数据提示与最近 5 条领域事件 |
| 规则配置 | `/rules` | 新建薪酬方案/单价规则；方案内配置薪资项（含固定额/外部项归属方式）、发布草稿、复制为新版本；单价规则当场发布新版本；分摊规则 |
| 数据导入 | `/import` | 作业/考勤 Excel 上传（均带组织列）、模板下载、拒收明细 |
| 算薪 | `/runs` | 按周期与组织范围（可按车队）跑批/重算、批次版本列表、按人实发版本对比 |
| 工资单 | `/payslips` | 列表 → 薪资项汇总与按组织小计 → 计价明细（规则版本可下钻到方案/单价/分摊规则） → 源作业/考勤记录钻取 |
| 异常队列 | `/exceptions` | 对账异常/方案套用失败，人工处理 |
| 领域事件 | `/events` | 最近发布并被订阅消费的领域事件（发生时间 `yyyy-MM-dd HH:mm:ss`、中文事件名（英文事件名）、业务载荷） |

REST API 提供同能力接口（`/api/...`），供外部系统或网关集成。主动适配器分包：`restful` 用 `@RestController` 返回 JSON/HTTP 状态码，面向程序集成；`web` 用 `@Controller` 返回 Thymeleaf 页面、表单绑定与 POST-Redirect-GET，面向人工操作；两者共用应用层服务与 DTO，均不直接访问存储。

## 业务演示场景（演示数据已铺好）

| # | 场景 | 验数点 |
|---|---|---|
| S1 | 装卸工计件+班次 | 张三 11 月实发 3104.00 = 底薪 3000 + 分拣 1000×0.05 + 夜班装卸 3×18 |
| S2 | 班组分摊 | 装卸班 10 吨：均分每人 30.00；切换按出勤工时权重 → 37.5/30/22.5/30/30 |
| S3 | 司机共驾 | 1000 公里主驾 6:4 → 480/320；按驾驶工时权重结果相同 |
| S4 | 日结临时工 | 李四 DAY 批次 200.00，无作业记录正常出单 |
| S5 | 小时工 | 考勤 8h×25 = 200.00 |
| M1 | 月中调价 | 调价装卸工 10×15 + 10×18 = 330.00，明细含两版单价快照 |
| M2 | 重复喂入 | 同源单号第二次导入拒收，明细不翻倍 |
| M3 | 确认后纠错 | 11 月已确认单不动；12 月跑批出调整项（冲销 -54 + 更正 36 = -18，夜班价 18） |
| M4 | 司机跨车队 | 同月 F1 城配驾驶 100km×1 + F2 干线驾驶 50km×2 → 按作业车队分别套方案，一张工资单净额 200，下挂 F1/F2 组织小计 |
| M5 | 固定项归属方式 | 主组织 F1 2 天、作业组织 F2 1 天：底薪 3000 按天数拆 2000/1000，税 300 仅 F1，奖金 101 仅指定组织 F3 |
| M6 | 按车队分别跑批 | 按 F1 跑批只计 F1 组织金额；全量跑批完整含 F1/F2 且不重复累加 |

**当场改价演示**：规则配置 → PR_LOAD_NIGHT 发布新版本 20（生效 2026-11-06）→ 算薪页重算 2026-12 → 版本对比可见张三 2982 → 2980（调整项 -18 → -20）。

## Excel 导入列

作业：来源系统/源单号/行号/组织/归属类型(PERSONAL|TEAM|TEMP_GROUP)/计薪主体ID/班组ID/成员(payeeId:role 分号分隔)/工序/数量/单位/作业日期(yyyy-MM-dd)/班次(DAY|NIGHT|ANY)/冲销目标键/纠错原因。  
考勤：来源系统/源单号/行号/组织/计薪主体ID/日期/班次/状态(PRESENT|ABSENT|LEAVE|OVERTIME)/出勤工时/出勤天数/应出勤天数。  
组织列必填：操作工填分拨、司机填实际作业车队；固定班组作业组织须与班组所属组织一致。导入页可下载空模板。幂等键 = 来源系统|源单号|行号，重复拒收；纠错 = 冲销（负数量+目标键+原因）+ 新记录。

## 架构（multi-maven，5 模块）

```
logistics-payroll/                父 pom（packaging=pom）
├── payroll-domain/               纯 Java 领域层，零编译/运行外部依赖
│   └── com.company.payroll.domain        # 按聚合根分包：payee/team/scheme（含 scheme.item）/price/allocation/
│                                          # work/attendance/payrollrun/payslip/paydetail/exception/tax
│                                          # + common（Period/Shift 等值对象）+ service（5 领域服务）；各聚合 XxxRepository 留主包
├── payroll-application/          应用层，依赖 domain + spring-context/spring-tx
│   └── com.company.payroll.application   # payroll.run/model/payslip/query、scheme（+ command/command.price/
│                                          # command.allocation/query/query.scheme/query.price/query.allocation）、
│                                          # party、fact、exception、tax：命令/查询服务、独立 Request/Response、QueryDao 接口
├── payroll-adapter-driven/       被动适配器，依赖 domain + application
│   └── com.company.payroll.adapter.driven  # persistence（根 PayloadCodec/PayloadRow；payroll/party/scheme/fact/exception 子包：
│                                          # MyBatis-Plus 写适配器与 QueryDao）、gateway.tax（手工税额）、event（本地/RabbitMQ 事件发布与消费桥接）、
│                                          # support（JsonSupport 统一 Jackson 配置，供 PayloadCodec 与 DomainEventJsonCodec 复用）
├── payroll-adapter-driving/      主动适配器，依赖 domain + application（不依赖 driven）
│   └── com.company.payroll.adapter.driving # restful（REST）、web（控制器 + PayeeNames；form 表单；support 标签/异常）、importer（EasyExcel 解析）
└── payroll-bootstrap/            启动入口、配置、资源与全量测试，依赖以上全部模块
    ├── com.company.payroll.PayrollApplication + common.config  # Spring 装配、演示数据装载
    ├── src/main/resources        # application.yml、templates/、static/
    └── src/test/java             # 全量单元/集成/ArchUnit 测试
```

依赖方向：`payroll-bootstrap → payroll-adapter-driving / payroll-adapter-driven → payroll-application → payroll-domain`；驱动与被动适配器互不依赖，`payroll-domain` 的 POM 无任何编译期外部依赖。单包主源码类文件数由门禁 `PKG-001` 约束 ≤9，按聚合根/用例族/协议再分子包（如 `domain.scheme.item`、`application.payroll.run`/`.query`、`persistence.payroll`、`web.form`）。

领域事件采用事务性发件箱 + 至少一次投递 + 消费端幂等：业务事务同写 `domain_event_outbox`，提交后与定时任务由中继器投递，失败指数退避重试、租约过期由其他实例回收；传输可切换（领域/用例零改动）：`payroll.events.transport=local`（默认，单实例本地 Spring 事件）或 `rabbitmq`（RabbitMQ 持久化消息，多副本实例消费；配 `spring.rabbitmq.*` 连接信息），消费桥接按 `processed_domain_event` 中事件 ID 去重。

生产替换（领域零改动）：Excel→MQ/API，H2→PostgreSQL/MySQL，手工税额→税务计算器，Thymeleaf→Vue3，无认证→SSO。

技术栈：Java 17 · Spring Boot 3.3.5 · MyBatis-Plus 3.5.7（写路径与查询路径）· H2 · EasyExcel 4.0.3 · Thymeleaf · ArchUnit · JUnit 5。

## 验收状态（规格 §8）

- [x] S1–S5/M1–M3 数字全部正确（154 测试 + 活链路实测）；实际业务上线前需结合企业制度与真实数据验收
- [x] 工资单 → 明细 → 源记录钻取链完整，含单价/分摊版本快照
- [x] 改单价发布新版本后重算，按作业日期分段计价正确
- [x] 重复导入拒收；冲销后明细链可追溯
- [x] 确认后工资单不可改（重算锁定复制），调整项挂下期
- [x] ArchUnit 边界测试通过（领域零框架依赖）
- [x] 多 Maven 模块拆分完成，持久化（写路径与查询路径）统一改用 MyBatis-Plus，`ddd_check.py --phase all` 29/29 PASS（含 MOD-001/002/003、PKG-001、COMMENT-001、CQRS-003）

## 许可证

采用 [MIT License](LICENSE)。版权人：abel_yang（GitHub：[@retreatIsAdvance](https://github.com/retreatIsAdvance)）。贡献前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。
