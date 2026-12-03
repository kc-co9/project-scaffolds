# ${rootArtifactId}-public-server

## 模块职责

承担 public-server 的模块组织或运行职责；实现边界以根架构与本模块 AGENTS.md 为准。

本模块为通用骨架，现有类和配置以源码为准。聚合模块只管理子模块；新增业务时先补充本模块的术语、不变量、配置及验证示例。

## HTTP 与日志

MVC Advice 保留框架状态码和 Allow 等协议头，未知错误返回通用提示；服务端只记录异常类型及最多 24 个堆栈位置，不输出异常消息或原因链。业务示例仍使用 409，新业务按用例定义映射。

RequestLoggingFilter 校验或生成 X-Request-Id，在同步请求期间写入并恢复 MDC，记录 method、路由模板、状态和 rtMs，不记录原始 URI、查询参数或请求体。异步 Servlet/SSE 与跨线程 MDC 不在当前保障内。

logback-spring.xml 提供控制台及非 test 环境文件日志；LOG_PATH 默认 logs，LOGGING_LEVEL_ROOT 默认 INFO。按日期和 100 MB 滚动，保留 14 天，归档总上限 2 GB（不含活动文件）。生产跨天轮转及磁盘故障仍需部署验证。

Actuator 原生 http.server.requests 配置 P50/P95/P99 和 SLO 桶；只公开 health/info，不默认公开 metrics。协议、requestId 与计时由独立 e2e-test 的真实 HTTP 回归覆盖；Filter 单测验证日志脱敏和 MDC 恢复。

## AI Harness 用法

1. 开始修改前读取 [Agent 指引](AGENTS.md) 和 [根架构](../../ARCHITECTURE.md)。
2. 跨模块任务先按 [计划约定](../../docs/PLANS.md) 记录范围和验收条件；当前任务由 [PROGRESS](../../PROGRESS.md) 索引。
3. 在仓库根目录运行聚焦验证：

```bash
bash scripts/verify.sh module ${rootArtifactId}-public-server
```

4. 模块依赖或公共契约变更完成后执行 `bash scripts/verify.sh full`。只有聚合结构或文档变更时先执行 `bash scripts/verify.sh drift`。
5. 使用 `bash scripts/verify.sh handoff` 生成本机会话交接摘要。详细任务恢复状态仍由活跃计划拥有。

命令、证据边界和独立评审方式见 [Harness Guide](../../docs/references/HARNESS_GUIDE.md)。

## 贫血模型分层检查

Controller 使用 `controller` 包，业务逻辑使用 `service` 包，持久化对象和访问实现使用 `repository.entity`、`repository.dao` 或 `repository.mapper` 包。依赖调整后从根目录执行 `bash scripts/verify.sh architecture`。本模块测试还验证 `/api/info` 的 Controller → Service 调用结果。

Service 涉及数据访问与事务时遵循 [DAO 规范](../../docs/references/DAO_GUIDE.md)，特别核对写入行数、回滚条件及跨 DAO 原子性。
