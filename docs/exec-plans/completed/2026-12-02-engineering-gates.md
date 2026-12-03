# 工程门禁对齐

## 范围

五套模板内置固定版本 Spotless；三套完整 Harness 增加 format、format-fix、packaging 和 full 门禁；所有生成项目检查可执行 JAR。补根 Agent 指引，修正文档中的过时数据源说明。只在贫血多模块保留已加入的 manager，不扩展主从或真实 MySQL 测试。

## 验收

- [x] 格式检查拒绝未格式化代码，修复模式允许预期内容变化但不代表测试通过。
- [x] 打包检查及正反例覆盖 Boot Manifest、启动类、依赖和普通 JAR。
- [x] 五套项目生成、格式、构建、测试、包检查通过；公共源同步通过。
- [x] 文档与当前环境、包归属和能力边界一致。

## 验证与恢复状态

- 状态：已完成并归档。实现与机器验收通过；独立 Review 尚未进行，不作为本轮归档阻塞项，不代表生产验收。
- `python3 scripts/test-packaging.py` 通过：有效产物、错误 Start-Class、普通 JAR 被误打成可执行包的正反例。
- `JAVA21_HOME=/Library/Java/JavaVirtualMachines/zulu-21.jdk/Contents/Home bash scripts/verify.sh` 最终通过；日志 `.verification/gates-acceptance.log`，目录 `.verification/run.RS361Z`。五套生成、格式、构建、测试和专项门禁通过，9 个可执行应用产物通过。完整 Harness 各 15 项自测通过。
- 首轮格式门禁暴露模板包占位符的 import 排序与展开后行长差异：公共持久化源在层路径替换后排序；包名长短仍需要创建项目后显式 spotless:apply 一次。维护端生成验收先执行该动作，然后冻结运行格式检查和 full；full 不自动修复。
- format-fix 自测覆盖预期变更、普通 format 不允许变更、格式器失败仍失败。运行记录保留开始和结束指纹。
- 格式化只作用真实 Java 临时副本，模板变量不作为 Java 标识符解析；模板维护入口为 scripts/format-templates.py。
- 后续可选工作：独立 Review；真实 MySQL、主从、环境部署不在本轮范围。模板仍安装为本地 1.0.0，已有生成项目不自动更新。
