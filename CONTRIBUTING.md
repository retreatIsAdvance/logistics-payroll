# 贡献指南

感谢关注 `logistics-payroll`。这是一个用于展示 DDD 分层、聚合建模、事务性发件箱与 CQRS 查询隔离的演示项目，欢迎提交 Issue 与 Pull Request。

## 开发约定

- 环境：JDK 17、Maven 3.9+。根目录 `./build.sh` 会自动查找 JDK17 与 Maven（可用 `JAVA_HOME` / `MAVEN_BIN` 覆盖）；已配置好 JDK17 与 Maven 的环境也可直接运行 `mvn`。
- 构建与测试：`./build.sh -q clean verify`；只跑测试：`./build.sh test`。
- 领域与业务规则变更遵循 TDD：先写失败测试，再写最小实现使其通过。
- 业务规则先登记到 `docs/ddd/rules.md`，并同步 `model.md`、`glossary.md`、`db.md` 与 `docs/ddd/log.md`。
- 交付前运行 DDD 门禁（需安装配套 Skill `ddd-development`）：

  ```bash
  python3 ~/.qoder/skills/ddd-development/scripts/ddd_check.py --root . --phase all
  ```

- 架构或分层变化时同步更新 `docs/ddd/architecture.md` 与根目录的 `物流薪酬-领域模型与架构.drawio`。
- 每个可验证单元在 `WORKLOG.md` 记录动作、原因与验证证据。

## 提交与 Pull Request

- 建议小步提交，提交说明写清「为什么改 / 改了什么 / 如何验证」。
- 新增或调整业务规则时，在 PR 描述中列出规则编号、实现位置、验证用例与测试结果。
- 不要提交 `target/`、`data/`、IDE 配置、本地日志、备份文件或任何真实个人/薪资数据。

## 数据与范围

仓库内演示人员、工号、组织与金额均为虚构数据；导入模板与示例仅用于功能演示。接入真实业务前请替换存储、认证、上游数据来源与税务计算实现，并补充权限与审计控制。

## 许可证

提交贡献即表示同意以 [MIT License](LICENSE) 授权你的贡献。
