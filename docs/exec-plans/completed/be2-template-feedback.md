# BE2 实践回补

## 目标与范围

将 BE2 实际开发中已暴露的通用缺陷回补到模板。Harness 由 scripts 共用源拥有；HTTP 适配由贫血模板的两个 Server 拥有；协作规则同步到三套模板。

非目标：库存业务、默认中间件或前端、JDK 降级、模板正式发布及 Git 提交。现有模板目录未初始化 Git；修改前源码备份位于 `/tmp/project-scaffolds-before-be2-update`，不含构建产物。

## 验收条件

- 第三方依赖和运行产物不影响文档检查与指纹；项目自有断链仍失败，非 loops 的 .pi 配置仍参与指纹。
- 贫血模板保留 MVC 协议状态和响应头，错误不泄露异常内容；同步请求日志提供 requestId、路由、状态和 RT，恢复 MDC。
- 两个 Server 有显式日志轮转配置和 HTTP 指标配置，指标端点不默认公开。
- 隔离提交不扩大验证结论；计划明确实现、测试、独立 Review 和交付缺口。
- 三套独立生成项目通过 full、生成检查和 Harness 合约检查。

## 状态

| ID | 任务 | 状态 |
| --- | --- | --- |
| T1 | 共用 Harness 扫描边界及正反例 | passing |
| T2 | 贫血模板 HTTP、日志与测试 | passing |
| T3 | 协作约定与文档同步 | passing |
| T4 | 三套项目生成验收 | passing |

## 验证记录

- 修改前：JDK 21 下 `bash anemic-archetype/src/main/resources/archetype-resources/scripts/verify.sh readiness` 通过；Maven 3.8.4，Zulu 21.0.10。
- 脚本先运行生成模板内 self-test，再执行 `python3 scripts/sync-harness.py --check`。
- 最终命令：`JAVA21_HOME=/Library/Java/JavaVirtualMachines/zulu-21.jdk/Contents/Home bash scripts/verify.sh`。

## 恢复状态

- 状态：已完成并归档。实现与机器验收完成；尚未进行独立 Review、正式版本发布或 Git 操作，不作为本轮归档阻塞项。
- 新增扫描回归已观察失败。但直接在未生成的 archetype-resources 内运行 self-test 还出现未替换模块路径错误，该运行不能作为有效的整套红灯证据；随后在已有生成项目的临时副本测试新增脚本，14 项全部通过。
- 第一轮完整验证失败：Spring `${LOG_PATH:logs}` 被 Velocity 解析；用 Velocity 字面量块保留 Spring 占位符后修复。日志 `/tmp/scaffolds-feedback-full.log`。
- 第二轮完整验证失败：新增 E2E 文件生成脚本误替换 APPLICATION_JSON 中的 APP，导致编译失败；恢复正确常量后修复。日志 `/tmp/scaffolds-feedback-full-2.log`。
- 第三轮执行上述最终命令通过：microservice 5、DDD 4、anemic 48 项 Java 测试，零失败、错误、跳过；每套生成项目 Harness 14 项自测通过，生成检查、模块聚焦、架构检查及 handoff 通过。日志 `/tmp/scaffolds-feedback-full-3.log`，生成目录 `.verification/run.QJdAFT`。
- 生成检查额外验证 Spring 环境占位符、Logback 运行时变量和项目名未被模板误替换。
- 后续可选工作：独立复核后按发布需要升级模板版本；当前安装已刷新本地 1.0.0 坐标，已有项目不会自动升级。
- 独立 Review 尚未执行；本机检查不代表生产日志轮转、异步 Servlet 或安全验收。
