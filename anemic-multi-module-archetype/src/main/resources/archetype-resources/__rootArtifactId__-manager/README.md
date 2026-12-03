# ${rootArtifactId}-manager

封装外部 HTTP、SDK、对象存储及其他技术能力，供两个 Server 的业务 Service 调用。当前只提供边界，不默认接入 Redis、OSS、SSO 或外部网络，不提供没有真实职责的转发 Demo。

## 依赖与职责

- manager 默认只依赖 common 和基础框架，不依赖 Server。
- persistence 不依赖 manager；需要持久化的业务编排优先由 Server Service 协调两者。
- 业务规则、权限决策和跨 DAO 事务归所属 Server Service；manager 负责协议转换、超时和外部错误转换。
- 新增集成时明确连接参数、调用超时、资源关闭、幂等和重试边界，补失败路径测试；禁止无界重试。
- 不将第三方 SDK 类型直接暴露为 HTTP 契约，不将凭据写入源码或日志。

## 验证

在项目根目录执行 `bash scripts/verify.sh module ${rootArtifactId}-manager`。当前没有可执行测试，构建结果为 build-only；新增集成后应补充有实际断言的测试。
