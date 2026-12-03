## HTTP 返回与异常处理

ResultAdvice 将本项目 Controller 返回的普通 JSON 对象包装为 ApiResponse：code、message、data。成功 code 为 OK；已有 ApiResponse 不重复包装。String、byte[]、Resource、流式响应、ResponseEntity、ProblemDetail、JsonNode、附件、非 JSON 和空响应保持原协议；Actuator、OpenAPI 等框架 Controller 不在包装范围内。无需统一包装的接口可显式返回 ResponseEntity。

ErrorAdvice 继承 Spring MVC ResponseEntityExceptionHandler，框架异常保留 HTTP 状态和响应头，如 400、404、405、415 及 Allow；参数不合法返回 400，BusinessException 返回 409，未预期异常返回 500。响应不包含异常内部详情，日志仅记录异常类型和有限堆栈位置，不记录异常消息或原因中的敏感信息。不照搬所有错误返回 HTTP 200 的策略。

ApiResponse 与 BusinessException 位于 common。DDD domain 不应抛出 HTTP 业务异常，由应用或接口边界转换。新增业务错误按实际 HTTP 语义设计，不把所有业务拒绝固定成 409。WebAdviceTest 验证成功包装、避免嵌套、原始响应跳过、错误状态和响应头；已有 HTTP E2E 继续保护参数校验和接口协议。
