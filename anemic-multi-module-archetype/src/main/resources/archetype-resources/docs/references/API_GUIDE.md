# 接口范例

前台和管理端各自提供 `POST /api/greetings`，请求 `{"name":"Alice"}`，成功返回 `{"code":"OK","message":"success","data":{"greeting":"Hello, Alice"}}`。

Request DTO 用 Bean Validation 校验必填及长度；Service 演示去空白及保留名称规则；Response DTO 描述结果；全局 Advice 映射参数错误为 HTTP 400 / INVALID_REQUEST、业务拒绝为 HTTP 409 / NAME_RESERVED，未知错误为 HTTP 500 / INTERNAL_ERROR 且不返回内部异常详情。

MVC Advice 基于 ResponseEntityExceptionHandler 保留框架状态及协议头；400/404/405/406/413/415 使用稳定错误码。Filter、容器和异步异常不因 MVC Advice 存在而自动获得同样处理。X-Request-Id 接受 1–64 位字母、数字、下划线或连字符，否则生成 UUID；同步日志不包含请求全文或原始 URI。

system 保留名只是演示规则，不代表真实业务要求。`/api/info` 保持简单的字符串信息响应，Actuator 使用原生协议响应，不自动套统一包装。新业务接口按自身 HTTP 语义选择状态码，不将全部业务错误固定为 409。

示例没有数据库、认证或事务。Service 单元测试与独立 HTTP E2E 保护正常、边界和失败路径。两个 Server 为独立示例，形成实际共享业务后再评估职责归属。
