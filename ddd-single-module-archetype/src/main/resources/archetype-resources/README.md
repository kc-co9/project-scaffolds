# ${artifactId}

单模块 DDD 骨架，使用 JDK 21、Spring Boot 3.5.14、Maven `[3.8.4,4)`。不拆分 Maven 子模块，不包含 AI Harness 或独立管理端。

```text
pom.xml
src/
├── main/
│   ├── java/<基础包路径>/
│   │   ├── Application.java
│   │   ├── interfaces/          Controller 和请求 / 响应 DTO
│   │   ├── application/         用例编排
│   │   ├── domain/
│   │   │   ├── model/           领域模型和不变量
│   │   │   └── repository/      存储端口扩展位置
│   │   └── infrastructure/     技术适配扩展位置
│   └── resources/application.yml
└── test/java/<基础包路径>/ApplicationTest.java
```

依赖方向为 interfaces → application → domain；infrastructure 实现领域端口。domain 不依赖 Spring、Controller 或基础设施实现。示例使用 Greeting 值对象演示规范化与不变量，应用服务编排调用，Controller 处理 HTTP。

repository 和 infrastructure 当前仅通过 package-info 保留扩展位置，不引入空 Repository 或假存储。DDD 的领域边界应随业务建立，不需要为每个对象机械创建聚合、工厂和事件。

## 建表字段约定

接入 MySQL 后，每张表统一包含以下五字段，关联表和只追加表也不省略：

| 字段 | 定义与语义 |
| --- | --- |
| id | BIGINT NOT NULL AUTO_INCREMENT，技术主键 |
| create_time | TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) |
| update_time | TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) |
| is_deleted | BIGINT NOT NULL DEFAULT 0；未删除为 0，删除时写本行主键 |
| version | BIGINT NOT NULL DEFAULT 0；乐观锁版本号 |

表使用 InnoDB、显式主键和注释；表和字段的字符集、排序规则继承数据库默认值，不单独指定。需要删除后重建的业务唯一索引包含 is_deleted，不能统一用 1 标记删除。普通查询与写入过滤未删除数据；乐观锁写入同时匹配旧版本、递增版本并检查影响行数。持久化字段与映射属于 infrastructure，不要求领域对象机械复制五字段。用真实数据库验证 ORM 配置和并发行为。

## 构建和启动

```bash
mvn clean verify
mvn spring-boot:run
```

默认端口为 8080。`POST /api/greetings` 接受 `{"name":"Alice"}`，返回 greeting 字段；空白或超过 50 字符的 name 返回 HTTP 400。`GET /actuator/health` 提供健康检查。构建后可运行 `target/${artifactId}-${version}.jar`。

默认依赖为 Web、Validation、Actuator、MyBatis-Plus、MySQL 驱动、Lombok（provided）和 Starter Test。3 项 HTTP 测试覆盖成功请求、校验失败和健康端点。新增存储时在 domain 定义所需端口，在 infrastructure 实现，并补充真实数据库集成测试。认证、统一错误协议和生产部署按实际业务补齐。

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
