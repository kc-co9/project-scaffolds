# ${rootArtifactId}-plugin

## 模块职责

plugin 提供通用技术集成的扩展位置。数据源、缓存、锁、消息、RPC、Session、Web 等能力接入时可按职责拆成子模块。当前不自动连接外部服务；只依赖 common 和基础框架，不依赖 gateway、service 或 management 的业务实现。

本模块为通用骨架，现有类和配置以源码为准。聚合模块只管理子模块；新增业务时先补充本模块的术语、不变量、配置及验证示例。

## AI Harness 用法

1. 开始修改前读取 [Agent 指引](AGENTS.md) 和 [根架构](../ARCHITECTURE.md)。
2. 跨模块任务先按 [计划约定](../docs/PLANS.md) 记录范围和验收条件；当前任务由 [PROGRESS](../PROGRESS.md) 索引。
3. 在仓库根目录运行聚焦验证：

```bash
bash scripts/verify.sh module ${rootArtifactId}-plugin
```

4. 模块依赖或公共契约变更完成后执行 `bash scripts/verify.sh full`。只有聚合结构或文档变更时先执行 `bash scripts/verify.sh drift`。
5. 使用 `bash scripts/verify.sh handoff` 生成本机会话交接摘要。详细任务恢复状态仍由活跃计划拥有。

命令、证据边界和独立评审方式见 [Harness Guide](../docs/references/HARNESS_GUIDE.md)。
