# 项目规则

## 改代码前必做

- 先写失败测试见红，再改到绿；小步可验证。
- 构建统一用 `./build.sh`（自动选择 JDK17 与可用 Maven，可用 `JAVA_HOME` / `MAVEN_BIN` 覆盖），CI 中可直接用 `mvn`。
- 每个单元更新 `WORKLOG.md` 与 `docs/ddd/log.md`；业务规则先登记到 `docs/ddd/rules.md` 并写测试；交付前运行 `scripts/ddd_check.py --phase all`（配套 `ddd-development` Skill）。
- 中文小步提交，提交信息说明为什么改、改了什么、怎么验证。
