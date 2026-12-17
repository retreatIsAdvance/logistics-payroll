# Changelog

本项目的所有重要变更都记录在此文件。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [0.1.0] - 2026-12-17

首个版本。

### Added

- 物流分拨操作工与司机的算薪原型：作业/考勤导入、可配置薪酬方案计价、跑批与重算、工资单与明细钻取、异常队列、领域事件查看。
- 多组织模型：分拨与车队平级，司机跨车队按实际作业组织匹配方案；固定额/外部项支持按天数拆分、归主组织、归指定组织；支持按组织分别跑批并汇总个人组织小计。
- 六边形 + CQRS + 多 Maven 模块结构（`layered-cqrs` / `multi-maven`），领域层零框架依赖，ArchUnit 守护依赖边界。
- 事务性发件箱与可切换事件传输：默认本地 Spring 事件，可选 RabbitMQ（至少一次投递、消费端幂等）。
- H2 文件库演示持久化、MyBatis-Plus 写路径与查询侧 `QueryDao`、EasyExcel 导入模板、Thymeleaf 页面与 REST API。
- DDD 产物（`docs/ddd/`）、八页可编辑架构图（`物流薪酬-领域模型与架构.drawio`）、设计稿与工作日志。
- 154 项测试、GitHub Actions CI、MIT License 与贡献指南。
