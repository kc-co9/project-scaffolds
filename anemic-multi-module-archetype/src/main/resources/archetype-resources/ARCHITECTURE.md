# 架构与所有权

## 架构模式

采用贫血模型：Entity / DTO 承载数据，Service 承担业务规则、编排及事务，DAO / Mapper 负责数据访问，Controller 适配 HTTP。Server 使用 manager、persistence 和 common；manager 与 persistence 分别依赖 common，两个 Server 不互相依赖。

## 外部能力适配

manager 封装外部 HTTP / SDK 等技术能力，默认依赖 common，不依赖 Server 或 persistence。Server Service 协调 manager 和 persistence，拥有业务规则、授权决策与事务。Controller 不直接调用 manager；当前未接入真实外部服务，不创建空转发实现。

## 模块地图

- [manager](${rootArtifactId}-manager/README.md)

- [common](${rootArtifactId}-common/README.md)
- [persistence](${rootArtifactId}-persistence/README.md)
- [servers](${rootArtifactId}-servers/README.md)
- [admin-server](${rootArtifactId}-servers/${rootArtifactId}-admin-server/README.md)
- [public-server](${rootArtifactId}-servers/${rootArtifactId}-public-server/README.md)

## 运行边界

可执行应用的入口、默认端口和启动方式见 [README](README.md)。local / box / prod 必须配置数据库并在启动时完成连接校验，test 明确使用 H2；缓存与服务发现尚未默认接入。数据所有权、失败语义及真实 MySQL 验证由所属模块记录。共享模块不持有具体业务状态。

## HTTP 与可观测性

两个 Server 各自拥有 MVC Advice、同步请求日志 Filter 和 Logback 配置，不放入无运行依赖的 common。Advice 保留协议状态及响应头；Filter 校验或生成 X-Request-Id，恢复 MDC，仅记录路由模板、状态和 rtMs。Actuator 提供 HTTP 指标，metrics 不默认公开。具体轮转配置与异步限制见所属 Server README；这些能力不代表已接入鉴权或生产验收。

## 架构变更

修改公共契约、部署边界或数据所有权时，在设计文档中记录动机、备选方案、兼容性和验证方式，并同步所属模块的 README 与 AGENTS。架构是否合理需要独立 Review；当前 drift 只验证文档及模块结构，不能证明业务语义。

## 贫血模型的包约定与门禁

Server 使用 `provider.app.controller` / `provider.admin.controller` 与同级 `service` 包；持久化使用 `repository.entity`、`repository.dao`、`repository.mapper`。Controller 委派 Service，Service 调用 DAO。当前项目信息示例只演示 Controller → Service，无需虚构 DAO。

通过 `architecture` 检查包依赖并使用负例验证拒绝直连 DAO。尚未引入的包允许为空；Service 事务与 DAO 集成需要接入实际数据库后验证。

## 测试聚合

`${rootArtifactId}-test` 聚合 [architecture-test](${rootArtifactId}-test/${rootArtifactId}-architecture-test/README.md) 和 [e2e-test](${rootArtifactId}-test/${rootArtifactId}-e2e-test/README.md)。前者集中检查跨模块边界，后者验证真实 HTTP 请求到 Service 的结果；Server 只保留启动测试和本地单元测试。普通 JAR 供测试模块依赖，带 `exec` classifier 的 JAR 用于独立启动。

当前没有可运行的压测负载或 HA 拓扑，因此暂不创建 load-test / ha 空模块；接入时先定义场景、环境、断言和清理契约。
