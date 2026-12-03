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
