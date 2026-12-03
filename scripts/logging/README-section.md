## 日志配置

每个可执行应用提供 logback-spring.xml，使用 Spring Boot 默认 SLF4J / Logback 依赖，无需额外引入日志实现。日志采用 UTF-8，包含时间、级别、应用名、requestId、线程、Logger 和消息。

local / box / prod 输出控制台及文件，路径由 LOG_PATH 控制，默认 logs；test 只输出控制台。文件按日期与大小滚动，单文件 100MB，保留 14 天，总归档上限 2GB，归档使用 gzip。应用名区分各 Server 文件；多实例部署应使用独立目录或日志采集。LOGGING_LEVEL_ROOT 控制根级别，默认 INFO，不默认输出 SQL 参数或请求体。

RequestLoggingFilter 接受 1–64 位字母、数字、下划线、连字符组成的 X-Request-Id，否则生成 UUID；响应返回同名头，并将 requestId 写入 MDC，完成后恢复或清理。HTTP 日志只记录方法、框架路由模板、状态及同步处理耗时，不记录原始 URL、查询参数、请求体或凭据。未匹配路由标记为 UNMATCHED。

当前 Filter 覆盖同步 Servlet 请求；异步请求的最终状态、跨线程与跨服务上下文传播需要专项实现和测试。没有接入 SkyWalking 或其他链路系统，不把 requestId 当成完整分布式 trace。单元测试验证 ID 校验、响应头、MDC 清理、失败日志和敏感输入不泄漏；实际归档与清理策略仍需部署环境验证。
