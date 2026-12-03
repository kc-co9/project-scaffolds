# AI Harness 用法

Harness 将项目指引、环境检查、任务状态和验证反馈保存在工程中。根 AGENTS / ARCHITECTURE 说明工作流程与边界，模块 README / AGENTS 提供局部事实，PROGRESS 与执行计划保存任务和恢复状态，scripts 提供可重复的检查入口。

## 命令

在生成项目根目录执行。需要 Bash、Python 3、Git、JDK 21 和 Maven `[3.8.4,4)`。

| 命令 | 实际覆盖 |
| --- | --- |
| `bash scripts/verify.sh format` | 固定版本 Spotless 检查 Java 格式，不改文件 |
| `bash scripts/verify.sh format-fix` | Spotless 修复 Java 格式；允许预期内容变化，不代表测试验收 |
| `bash scripts/verify.sh packaging` | 检查 clean verify 后的 Boot JAR 与普通 JAR；不执行构建 |
| `bash scripts/verify.sh readiness` | 检查 java/mvn/git，核对 Java 主版本并记录 Maven 环境；构建时由 Enforcer 检查 Maven 实际运行环境 |
| `bash scripts/verify.sh drift` | 模块 README/AGENTS、本地文件链接、聚合模块无生产 Java |
| `bash scripts/verify.sh module <artifactId>` | 指定模块及依赖的 Maven test，统计本次新增或更新的 Surefire 报告 |
| `bash scripts/verify.sh architecture` | clean test，只选择 `*ArchitectureTest` 和 `LayeringTest`；无实际测试则失败 |
| `bash scripts/verify.sh e2e` | clean test，只选择 `*E2eTest`；当前只有贫血模板提供这些用例，其他模板无用例会失败 |
| `bash scripts/verify.sh self-test` | 检查器正反例、运行记录、日志、锁和中断处理测试 |
| `bash scripts/verify.sh quick` | drift 与跳过测试的 compile，只表示构建反馈 |
| `bash scripts/verify.sh full` | readiness、自测、drift、格式检查、clean verify、JAR 产物检查；必须有实际测试且无失败、错误或跳过 |
| `bash scripts/verify.sh report` | 汇总各模式、各模块最近结果并重算 fresh，不重新测试 |
| `bash scripts/verify.sh handoff` | report、PROGRESS 内容、验证摘要、日志路径和 Git 状态 |

module 没有实际测试时，结果记录 `testOutcome=no-tests`、`verificationKind=build-only`，表示 Maven 构建成功，不表示测试通过。测试数量包含本次执行的依赖模块用例；具体覆盖以 testReports 中的报告路径为准。未变化的旧报告不会计入本次测试。

先做聚焦验证，修复或说明失败原因后再扩大范围。quick 不作为交付验收。公共依赖和集成修改在内容定稿后运行 full；纯文档修改运行 drift。

## 运行记录和日志

| 路径 | 内容 |
| --- | --- |
| `.harness/runs/<runId>/result.json` | 独立运行记录，保留历史 |
| `.harness/runs/<runId>/output.log` | 实际子命令及合并的 stdout / stderr |
| `.harness/verifications/<mode>.json` | 非模块模式的最近结果 |
| `.harness/verifications/module--<artifactId>.json` | 指定模块最近结果，不覆盖其他模块 |
| `.harness/report.json` | 当前内容对应的最近结果汇总 |
| `.harness/handoff.md` | 任务入口、PROGRESS、验证与 Git 状态摘要 |

记录包含运行 ID、模式、模块、时间、退出码、实际命令及其退出码、内容指纹、系统 / Python 信息、可用的 Git revision。readiness 和构建模式还记录 Java / Maven 环境。测试证据包含报告路径、数量和 SHA-256；原始 XML 仍在各模块 target/surefire-reports，后续 clean 会删除，应按长期保留需要另行归档。

每次运行先写入 running 状态，再执行检查。正常完成记录 passed 或 failed；SIGINT / SIGTERM 记录 incomplete 并停止子命令进程组。SIGKILL、断电等无法执行清理，可能留下 running 记录和锁，不应视为通过。

`.harness/build.lock` 阻止并发 Harness 检查。遇到锁时先读取其中的 PID 和 runId，确认对应进程已停止，再删除遗留锁。锁不阻止绕过 Harness 直接运行 Maven；不要并发写同一 target。并行任务先划分文件所有权，最终 full 安排稳定窗口；其他任务持续写入时按 Git Guide 使用隔离快照，不放宽指纹稳定性判定。

这些进程和信号处理使用 POSIX 进程组，适用于 macOS / Linux；Windows 使用 WSL。运行日志可能含应用输出，应按项目的数据保护规则管理。

## 证据有效性

fresh 只表示项目内容匹配且运行期间稳定，与 status 独立。失败结果也可能 fresh=true。运行期间内容变化返回 incomplete。环境、第三方依赖和外部服务变化不由内容指纹证明。

文档扫描与指纹排除 .git、.idea、target、.harness、__pycache__、node_modules、dist、logs 和根 .pi/loops；其他 .pi 配置仍参与检查。源码、POM、文档变化都会使旧记录过期。report / handoff 不执行测试，也不证明独立 Review 已完成。

.harness 是可重建的本机输出。任务目标、设计决定、阻塞、命令与结论保存在执行计划中；不要只留在聊天或日志中。handoff 引用这些事实，不自动判断任务是否完成。

## 架构门禁

| 骨架 | 自动规则 | 正反例与限制 |
| --- | --- | --- |
| microservice | common / plugin 不依赖 service、gateway、management；Facade 不依赖 Server；domain 不依赖 Spring、interfaces、application、infrastructure | 生产类扫描排除测试；负例分别证明共享、Facade、domain 规则可以拒绝违规。检查范围限测试 classpath 中的类 |
| ddd | domain 不依赖 Spring、application、infrastructure、interfaces、starter；application 不依赖 infrastructure、interfaces、starter | 在 public-server 的测试中扫描其 classpath；领域与应用规则均有负例。未来不在该 classpath 的模块应扩展测试依赖或新增门禁 |
| anemic | Controller 不依赖 repository / dao / mapper / entity；Service 不依赖 Controller；repository / common 不依赖 provider；public / admin 不交叉依赖 | 已有直连 DAO 负例。事务正确性、数据库约束和反射等间接依赖需要专项验证 |

空扩展层允许没有生产类，规则通过不等于该层已有行为覆盖。包依赖规则不替代业务测试、真实数据库集成或独立设计 Review。新增规则应先约定职责和包名，再补稳定正反例。

## 当前工程契约

local / box / prod 必须提供数据库参数，数据源在启动时实际初始化和校验；Mapper 与 DemoService 无条件装配。test 明确使用 H2，不通过静默禁用数据源使测试通过。H2 与 SINGLE 路由测试不能证明真实 MySQL 或业务分片验收。

Filter 属于 filter，Advice 属于 advice，Transformer 属于基础包顶层 transformer，DTO 属于 model.dto。MapStruct 实现由编译器生成；含凭据配置不使用自动泄露字段的 toString。包归属与数据源装配需要结合源码 Review；现有 drift 仍只检查文档和模块结构，不宣称自动覆盖业务语义。

仅贫血多模块包含 manager；Controller 经 Service 调用 manager，manager 不依赖 Server 或 persistence，业务 Service 协调外部能力与持久化。两套单模块没有完整 Harness，使用相同的 Maven Spotless 与 verify 门禁。

format-fix 记录 startedFingerprint 和最终 fingerprint，预期修改可成功，但不等于测试或独立 Review 通过。format 修复失败保持 failed。打包检查只读取实际产物，不证明目标部署环境可用；后续 architecture 的 clean 会删除这些产物，需重新 clean verify 后才能再执行 packaging。

## 维护

工程规范入口见 [索引](index.md)。计划状态、验收语义、安全、可靠性、HA、容量和生产部署仍由相应文档、测试与 Review 负责。当前没有自动 AI 评分或自动审批。

模板维护端以 scripts/harness-runtime.py、scripts/harness-contracts.py、scripts/harness-guide.md 为共同事实源，执行 `python3 scripts/sync-harness.py` 同步到三套模板，`--check` 检查漂移。生成项目保持自包含，可按自身需要演进脚本。
