# ${rootArtifactId}

`anemic` 贫血模型工程骨架。只提取模块和分层设计，不包含原项目的聊天、短链、广告、账号或权限业务代码，也未复制原项目的配置、凭据或未提交改动。

## 工程如何组织

这是一个以 Service 为业务中心的贫血模型工程。前台与管理端分别启动，共享公共能力和持久化模块；两个 Server 不互相引用实现。Entity / DTO 主要承载数据，业务规则和事务留在 Service，不要求建立 DDD 聚合或领域仓储端口。

```text
${rootArtifactId}/
├── ${rootArtifactId}-common                  公共响应、异常与工具
├── ${rootArtifactId}-persistence             Entity、DAO、Mapper
├── ${rootArtifactId}-manager                 外部 HTTP / SDK 技术适配
├── ${rootArtifactId}-servers                 应用聚合
│   ├── ${rootArtifactId}-public-server       前台 Controller、Service、DTO
│   └── ${rootArtifactId}-admin-server        管理端 Controller、Service、DTO
└── ${rootArtifactId}-test                    专项测试聚合
    ├── ${rootArtifactId}-architecture-test   分层依赖与模块隔离
    └── ${rootArtifactId}-e2e-test            真实 HTTP 请求链路
```

普通模块依赖方向是 `Server → manager / persistence → common`，manager 不反向依赖 Server，也不直接依赖 persistence；专项测试依赖被测应用。Server 内保留本地单元测试和启动测试，跨模块架构规则与 HTTP 旅程集中在 test 下维护。

## 请求如何执行

```text
HTTP → Request DTO / 参数校验 → Controller → Service
                                              ↓
                                  DAO / Mapper → 数据库
                                              ↓
                               结果转换 → Response DTO
                                              ↓
                                      ApiResponse → HTTP
```

当前没有数据库，DAO / Mapper 是扩展位置。`POST /api/greetings` 是完整的内存示例：Request DTO 校验姓名，Controller 委派 Service，Service 演示去除首尾空白与保留名判断，Response DTO 通过 ApiResponse 返回；参数错误与业务拒绝由全局 Advice 映射。

例如请求 `{"name":"Alice"}`，返回 `{"code":"OK","message":"success","data":{"greeting":"Hello, Alice"}}`。空白姓名返回 HTTP 400 / INVALID_REQUEST，演示保留名 system 返回 HTTP 409 / NAME_RESERVED。示例规则可以随实际业务替换；业务错误的 HTTP 状态按具体语义选择。

开发时先阅读所属模块的 README / AGENTS，再实现 Service 及行为测试；需要持久化时在 persistence 接入 Mapper，补充真实数据库映射和事务测试。完整工程规范入口见 [规范索引](docs/references/index.md)。

## 环境

JDK 21，Spring Boot 3.5.14，Maven 3.8.4+。构建时检查 JDK 21 和 Maven 版本。

基础依赖配置：common 提供 Lombok（provided）、Jackson Java Time / 参数名支持、SLF4J、Commons Lang / Collections 和 Guava；Server 使用 MapStruct、AOP 和 springdoc，接口描述位于 `/v3/api-docs`，界面位于 `/swagger-ui.html`。父 POM 配置 Lombok / MapStruct 注解处理器及 binding；Lombok 为 provided，需要使用其注解的模块应自行声明依赖。参数校验使用 jakarta.validation。

persistence 已内置 MyBatis-Plus 3.5.14、JSQLParser 和 MySQL 驱动；Redisson 等其他集成仍按需声明。配置按 local / box / test / prod 分环境，local / box / prod 必须配置数据库连接，test 显式使用测试数据源，详见下文持久化说明。
原项目技术栈较旧，仅为保持基线兼容而保留；用于生产前应评估依赖升级与安全风险。

## 模块

- `${rootArtifactId}-common`
- `${rootArtifactId}-persistence`
- `${rootArtifactId}-manager`
- `${rootArtifactId}-servers`（聚合模块）
- `${rootArtifactId}-public-server`
- `${rootArtifactId}-admin-server`

## 构建与启动

在根目录执行 `mvn clean verify`。在 IDEA 中导入根 `pom.xml`，然后运行对应的启动类：

- `AppApplication`：端口 `8080`，模块 `${rootArtifactId}-public-server`。
- `AdminApplication`：端口 `8081`，模块 `${rootArtifactId}-admin-server`。

每个应用提供 `/actuator/health`。构建后也可执行 `java -jar <模块路径>/target/<artifactId>-<version>-exec.jar`。

默认无需 MySQL、Redis 或 Nacos。`application-local.yml` 是后续接入基础设施的配置入口；需要补充依赖、配置和环境变量后才启用，不包含空实现或假连接配置。

## 边界与扩展

采用贫血模型：Entity / DTO 主要承载数据，业务规则、流程编排和事务边界由 Service 承担，DAO / Mapper 负责数据访问，Controller 处理 HTTP 请求与响应。

`common` 放置公共响应、异常和工具；`persistence` 提供数据实体和 DAO / Mapper 的扩展位置；两个 Server 分别组织 Controller、Service 和 DTO。公共模块不依赖业务模块，聚合模块不放 Java 代码。`package-info.java` 标记新增代码的扩展位置。当前提供项目信息与问候接口的 Service 示例，尚未接入数据库或实际业务持久化。

前台和管理端分别启动，管理端没有认证授权实现；部署前必须补齐访问控制。

## DAO 与持久化约定

调用方向为 `Controller → Service → DAO / Mapper → 数据库`：

- Service 负责业务判断、权限决策、流程编排和跨 DAO 事务；Controller 不直接访问持久化层。
- Entity 承载数据，Mapper 负责映射与 SQL；存在真实数据访问组合或存储封装职责时再增加 DAO，不创建只做转发的 Dao / DaoImpl。
- DAO / Mapper 不接收 HTTP Request、不返回 API Response，也不反向调用业务 Service。请求和响应 DTO 留在 Server。
- 查询明确空条件、分页上界和稳定排序；写入检查受影响行数，并按用例区分不存在、版本冲突与幂等重复。唯一性由数据库约束兜底。
- 接入数据库后使用隔离的目标数据库验证映射、约束、并发和事务回滚；Mock 测试或架构检查通过不代表持久化正确。

完整规则见 [DAO 与持久化规范](docs/references/DAO_GUIDE.md)，SQL 编写要求见 [SQL 规范](docs/references/SQL_GUIDE.md)。当前尚未接入数据库或 SQL 自动检查器；规范中的语义要求由 Review 与后续集成测试验证。

## AI Harness

根 [Agent 指引](AGENTS.md) 提供任务路由，[架构说明](ARCHITECTURE.md) 定义所有权，[PROGRESS](PROGRESS.md) 保存当前任务入口。每个模块都有自己的 README 和 AGENTS，使用模块级说明开展局部开发。

```bash
bash scripts/verify.sh readiness
bash scripts/verify.sh drift
bash scripts/verify.sh full
bash scripts/verify.sh handoff
```

日常开发先做聚焦测试，quick 只编译而不运行测试；交付前执行 full。完整命令、计划管理、证据边界与独立 Review 见 [Harness Guide](docs/references/HARNESS_GUIDE.md)。

贫血模型专用门禁：`bash scripts/verify.sh architecture` 检查 Controller / Service / 持久化包依赖。完整验收 `full` 已包含这些架构测试，无需在 full 成功后重复运行。实体贫血程度、事务边界与跨 Server 耦合由专项 Review 检查。

## 测试模块

- `${rootArtifactId}-test`：测试聚合。
- `${rootArtifactId}-architecture-test`：统一分层与模块隔离检查。
- `${rootArtifactId}-e2e-test`：前台、管理端 HTTP → Controller → Service 的真实请求测试。

在根目录执行 `bash scripts/verify.sh architecture` 或 `bash scripts/verify.sh e2e`；`full` 包含两者。可执行产物使用 `*-exec.jar`，普通 JAR 供跨模块测试引用。

## HTTP 返回与异常处理

默认 Guava 单进程总量限流覆盖 /api 与 /api/**，速率 100 permits/s，超限返回 HTTP 429 / RATE_LIMITED。通过 RATE_LIMIT_ENABLED、RATE_LIMIT_PERMITS_PER_SECOND 配置。OPTIONS、健康检查与文档不参与限流。Guava 允许平滑突发，多实例各自计数，不是严格窗口或分布式配额；部署前按负载调整。请求日志 Filter 在限流前运行。

ResultAdvice 将本项目 Controller 返回的普通 JSON 对象包装为 ApiResponse：code、message、data。成功 code 为 OK；已有 ApiResponse 不重复包装。String、byte[]、Resource、流式响应、ResponseEntity、ProblemDetail、JsonNode、附件、非 JSON 和空响应保持原协议；Actuator、OpenAPI 等框架 Controller 不在包装范围内。无需统一包装的接口可显式返回 ResponseEntity。

ErrorAdvice 继承 Spring MVC ResponseEntityExceptionHandler，框架异常保留 HTTP 状态和响应头，如 400、404、405、415 及 Allow；参数不合法返回 400，BusinessException 返回 409，未预期异常返回 500。响应不包含异常内部详情，日志仅记录异常类型和有限堆栈位置，不记录异常消息或原因中的敏感信息。不照搬所有错误返回 HTTP 200 的策略。

ApiResponse 与 BusinessException 位于 common。DDD domain 不应抛出 HTTP 业务异常，由应用或接口边界转换。新增业务错误按实际 HTTP 语义设计，不把所有业务拒绝固定成 409。WebAdviceTest 验证成功包装、避免嵌套、原始响应跳过、错误状态和响应头；已有 HTTP E2E 继续保护参数校验和接口协议。

## 内置 MyBatis / MyBatis-Plus

### Lombok 与 MapStruct

Lombok 1.18.42 用于 BaseEntity、DemoEntity、DatasourceProperties 的 getter/setter，以及 DemoService 的必需参数构造器。配置类包含密码，不使用会生成 toString 的 @Data；实体也不默认生成 equals/hashCode 或 toString。Java record 和带领域不变量的模型保留原实现。

MapStruct 1.5.5.Final 的 DemoTransformer 位于 Java 基础包下唯一的顶层 transformer 包，不嵌套在 persistence、infrastructure 或 datasource 内；DemoRecordDto 位于顶层 model.dto，使用 Transformer 命名，与 MyBatis 的 mapper 包区分。它通过 Spring Bean 将 DemoEntity 映射到不可变 DemoRecordDto，覆盖继承的主键、时间、删除标记与版本；unmappedTargetPolicy=ERROR 防止新增目标字段被静默遗漏。DemoService.findActiveDtoByBusinessCode 演示调用。父 POM 或单模块 POM 显式配置 Lombok、mapstruct-processor 和 lombok-mapstruct-binding 注解处理器；不得手写生成的 DemoTransformerImpl。DTO 是持久化映射示例，不要求直接作为公共 HTTP 契约。

BaseService<M, T> 继承 MyBatis-Plus ServiceImpl，约束 T extends BaseEntity，提供 CRUD、分页、getQueryWrapper / getUpdateWrapper、isExist 和三个 IgnoreEmpty 批量方法。空或 null 集合返回 false，非空批量方法使用 REQUIRED 事务并对 Exception 回滚；批量大小与失败行为仍由用例明确。它是持久化技术基类，不是 DDD 应用服务或领域服务。具体子类通过 @Service 注册，跨 DAO 的业务事务由上层统一控制。没有默认添加独立 DAO 转发层，也不提供无排序语义的 getFirst；存在性使用 exists 查询。

默认包含 MyBatis-Plus Boot 3 Starter 3.5.14（已包含 MyBatis，不叠加普通 MyBatis Starter）、JSQLParser 扩展、MySQL JDBC 驱动和 Druid 1.2.27 连接池。持久化所属层提供 BaseEntity 与 MybatisConfiguration；DDD domain 不继承 ORM 基类。

BaseEntity 包含 Long id、Instant createTime / updateTime、Long isDeleted 和 Long version。主键自增，删除标记为 0 / 本行主键，version 初始为 0 并标注 @Version。时间由建表默认值维护，读取后可获得数据库时间，不配置重复的 Java 自动填充器。

MybatisConfiguration 注册乐观锁、防无条件 UPDATE / DELETE 和 MySQL 分页插件，分页大小限制为 200。插件不替代租户 / 权限范围过滤，也不保证 deleteById 自动执行乐观锁；需要版本保护的删除应显式带版本条件，并检查影响行数。Mapper 使用 MyBatis-Plus BaseMapper 或 MyBatis XML / 注解，接口用 @Mapper 标记并放在持久化所属包下，启用数据源后扫描这些接口；不额外复制没有调用价值的 BaseMapper 包装。

配置按 local、box、test、prod 环境区分。application.yml 默认选择 local；local / box / prod 必须提供 DB_URL（完整 JDBC URL）、DB_USERNAME、DB_PASSWORD。数据源、Mapper 扫描与 DemoService 无条件装配，不使用 enabled 条件注解；缺参、连接失败或非法模式会阻止启动。test 使用显式配置的 H2，所有 SpringBootTest 明确选择 test，不以跳过数据库掩盖错误。启动示例：

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

application-local.yml、application-box.yml、application-test.yml、application-prod.yml 分别保存环境配置，绑定 app.datasource 到 DruidDataSource（使用 url 而非 jdbc-url），初始连接 1、最小空闲 1、最大连接 20、获取连接等待上限 30 秒；这些值是起始配置，应按数据库连接预算和负载调整。Bean 销毁时关闭连接池，不默认开放监控 Servlet。MyBatis-Plus 基于该数据源自动创建 SqlSessionFactory。不要将密码写入仓库。统一禁用 Spring 默认数据源创建，由项目无条件显式构建并初始化 Druid，启动时获取连接校验。每次只选择一个环境，部署不得选择 test。

PersistenceTest 断言实际数据源为 Druid、URL 和连接池参数绑定成功，并使用 H2 验证主键回填、时间映射、乐观锁冲突、逻辑删除标记与无条件更新拦截。H2 以 runtime 引入，因为 ShardingSphere 5.5.2 的元数据路径引用 H2 类型，即使物理数据库为 MySQL 也保留该依赖；生产配置不默认选择 H2。该测试只证明 MyBatis 映射和插件基本接线，不替代 MySQL 时间、唯一约束、锁和执行计划的集成验证。不自动执行 SQL 脚本。

### ShardingSphere JDBC

内置 ShardingSphere JDBC 5.5.2。DB_MODE 默认 druid，设置为 sharding 后使用 ShardingSphere 包装 Druid 物理数据源 ds_0；其他值直接报错。微服务模板通过 SHARDING_CONFIG_LOCATION 指定独立规则文件，默认 classpath:sharding-rules.yaml。DDD 和贫血模板不生成独立规则文件，将规则合并到各环境 application 配置的 app.datasource.sharding.rules-yaml 多行块，直接从 Spring Environment 读取，不生成临时文件。内嵌规则涉及分片表达式时使用 ShardingSphere 的 `$->{...}` 形式，避免 `${...}` 被 Spring 当作占位符解析；连接凭据来自环境配置。规则缺失、解析失败和连接异常均阻止启动。

默认规则仅将 ds_0 的表登记为 SINGLE，不假装已经实现分库分表。实际分片需按业务补充 SHARDING 规则、分片键、数据节点和迁移方案；扩展多数据源时明确每个 Druid 池的连接预算和关闭所有权。测试使用 ShardingSphere + Druid + H2 实际执行写入和查询，不替代真实 MySQL 分片路由、事务或迁移验收。

### 可删除的 Mapper / Service 示例

service/DemoService 继承 BaseService<DemoMapper, DemoEntity>，通过 @Service 无条件注册；依赖的数据源或 Mapper 装配失败时启动即失败。create 演示参数校验、实体构造、继承的 save 和主键返回；findActiveByBusinessCode 委托自定义 XML 查询并返回 Optional；getById、removeById 等直接继承。唯一性由数据库唯一索引兜底，不用先查再写伪造并发保证，不额外增加无职责的接口 / Impl。DDD 中它只是基础设施持久化服务，领域规则与跨仓储编排仍属于 domain / application。

持久化所属层包含 entity/DemoEntity（继承 BaseEntity）与 mapper/DemoMapper（继承 MyBatis-Plus BaseMapper），resources/mapper/demo/DemoMapper.xml 演示 namespace、resultMap、显式查询字段和参数绑定。findActiveByBusinessCode 显式过滤 is_deleted = 0；自定义 XML 不应假设 ORM 自动添加逻辑删除条件。

resources/sql/demo-ddl.sql 提供 MySQL 建表参考：五个标准字段、business_code 和包含 is_deleted 的唯一索引，字符集与排序规则继承数据库。该文件不会随应用启动执行，启用数据库后需在隔离开发库中手动审核并执行。没有新增公开的数据库 CRUD 接口，也不改变现有无数据库的 greetings 示例。

PersistenceTest 使用实际 DemoMapper 与 XML 验证主键、时间与版本映射、参数绑定（含 SQL 注入样式输入）、删除后查询不可见及相同编码重建。H2 测试使用独立的兼容建表语句，不声称执行过 MySQL DDL；MySQL 特有语义仍需真实数据库验证。新增业务后可以整体删除 DemoService、DemoEntity、DemoMapper、DemoTransformer、DemoRecordDto、XML、DDL 和对应演示测试。

## 日志配置

每个可执行应用提供 logback-spring.xml，使用 Spring Boot 默认 SLF4J / Logback 依赖，无需额外引入日志实现。日志采用 UTF-8，包含时间、级别、应用名、requestId、线程、Logger 和消息。

local / box / prod 输出控制台及文件，路径由 LOG_PATH 控制，默认 logs；test 只输出控制台。文件按日期与大小滚动，单文件 100MB，保留 14 天，总归档上限 2GB，归档使用 gzip。应用名区分各 Server 文件；多实例部署应使用独立目录或日志采集。LOGGING_LEVEL_ROOT 控制根级别，默认 INFO，不默认输出 SQL 参数或请求体。

RequestLoggingFilter 接受 1–64 位字母、数字、下划线、连字符组成的 X-Request-Id，否则生成 UUID；响应返回同名头，并将 requestId 写入 MDC，完成后恢复或清理。HTTP 日志只记录方法、框架路由模板、状态及同步处理耗时，不记录原始 URL、查询参数、请求体或凭据。未匹配路由标记为 UNMATCHED。

当前 Filter 覆盖同步 Servlet 请求；异步请求的最终状态、跨线程与跨服务上下文传播需要专项实现和测试。没有接入 SkyWalking 或其他链路系统，不把 requestId 当成完整分布式 trace。单元测试验证 ID 校验、响应头、MDC 清理、失败日志和敏感输入不泄漏；实际归档与清理策略仍需部署环境验证。

## 格式与打包验证

使用 `mvn spotless:check` 只读检查、`mvn spotless:apply` 修复 Java 格式；工具固定为 Spotless 2.43.0 / Google Java Format 1.24.0 AOSP。`mvn clean verify` 包含格式门禁，不自动修复。完整 Harness 另外支持 format、format-fix、packaging，full 在测试前检查格式，构建后核对 Boot JAR / 普通 JAR；单模块项目不生成 Harness。
