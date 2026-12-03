# DAO 与持久化规范

本规范用于贫血模型的持久化接入。当前模板内置 MyBatis-Plus、MySQL 驱动、五字段 BaseEntity 与插件配置，并用 H2 验证基本接线；尚无业务 DAO、真实 MySQL 或跨 DAO 事务集成测试。SQL 编写要求见 [SQL Guide](SQL_GUIDE.md)，测试分层见 [测试规范](UNIT_TEST_GUIDE.md)。

## 职责与调用方向

```text
Controller → Service → DAO → Mapper → 数据库
                          或
Controller → Service → Mapper → 数据库
```

- Service 拥有业务判断、权限决策、用例编排与事务边界。
- Entity 表达持久化数据，不实现业务流程，不接收 HTTP 请求，也不直接返回给 Controller。
- Mapper 表达数据库映射和 SQL 操作。MyBatis Mapper 接口由框架生成代理，无需手写同形 Impl。
- DAO 封装有实际价值的数据访问组合、持久化错误转换或存储细节；单个 Mapper 已能表达的数据访问不增加只做转发的 DAO。项目可以直接由 Service 调用 Mapper，但 Controller 仍必须经过 Service。
- DAO 与 Mapper 不调用 Controller、业务 Service、远程业务服务，不执行授权、发通知或业务状态机。不要在 DAO 里隐式开启第二条业务流程。
- 当前约定使用 `repository.entity`、`repository.dao`、`repository.mapper` 包；这个 repository 是持久化包名，不要求建立 DDD Repository 接口或聚合。

## 命名与接口

- 持久化实体使用 `XxxEntity`，Mapper 使用 `XxxMapper`，有独立职责的 DAO 使用 `XxxDao`；不机械创建 Dao / DaoImpl 对。
- 方法表达操作与结果，如 `findById`、`findByIds`、`insert`、`updateByIdAndVersion`、`deleteById`。存在多个 ID 或状态时在名称与参数中明确主体，避免含混的 `saveOrUpdate` 隐藏实际行为。
- 请求、响应 DTO 留在 Server，持久化层不接收 HTTP Request 或返回 API Response。过滤条件复杂时用明确的 `XxxQueryCondition`，不要透传 HTTP 对象或裸 Map。
- 不把 ORM 的 Wrapper、Session、连接或分页实现作为公共 HTTP 契约。Service 内部能否使用具体框架类型由项目持久化约定决定；不要为了隐藏一个类型增加无调用价值的包装层。
- 实体与 DTO 以明确映射转换；只更新允许变更的字段，不把请求对象无差别复制到 Entity 后全字段更新。

## 查询约定

- 单条查询可使用 Optional 或框架原生可空结果，项目内保持一致，并由 Service 解释不存在的业务含义。集合查询返回空集合，不返回 null。唯一查询遇到多行属于数据或契约异常，不静默取第一条。
- 输入 ID 集合为空时直接返回空结果；不能省略条件后变成全表查询。批量操作明确数量上界与分批策略。
- 分页查询明确页码或游标、大小上限及稳定排序；排序字段使用允许值映射。相同排序值使用唯一键补充顺序，避免翻页重复或遗漏。
- 明确逻辑删除、租户、数据范围及唯一性条件；访问权限由 Service 决定，DAO 接收明确的范围参数并执行过滤，不能靠 Controller 提前过滤结果保证安全。
- 查询显式列出列名，避免 N+1、循环单条查询与无界全量加载。是否需要 JOIN、批量预取或 EXPLAIN 由实际查询与数据规模决定。

## 写入结果与并发

- insert、update、delete 明确返回主键、受影响行数或其他具体结果。需要后续副作用的写入必须先确认持久化成功。
- 影响 0 行由用例契约解释：可能是不存在、版本冲突、幂等重复或允许的无匹配；不能统一当成功，也不能统一抛同一种异常。需要区分时设计条件与结果，不能用事后查询猜测写入时的事实。
- 唯一性必须由数据库约束兜底；先查再写只改善提示，不能解决并发竞争。重复键错误在明确边界转换为稳定业务结果，不吞掉其他 SQL 异常。
- 乐观锁使用业务条件与版本条件共同更新，并检查行数；悲观锁只在明确事务内使用，记录锁范围、顺序和超时。不要默认对整个 Service 加锁。
- 每张表统一包含 SQL Guide 约定的五个标准字段。逻辑删除标记使用 0 / 本行主键，需要删除后重建的唯一索引包含 is_deleted；业务数据契约明确删除与重建行为。禁止将缺少 WHERE 的批量写入作为便捷入口。
- 不输出参数化 SQL 的敏感实参、凭据或完整 Entity 到日志。

## 事务与外部副作用

- 一个用例跨多个 DAO 的原子性由 Service 事务控制。DAO 不自行 commit，不随意使用 REQUIRES_NEW 分割原子操作；确有技术事务需求时说明原因与失败语义。
- 使用 Spring 事务时验证代理调用是否生效，明确受检异常、捕获异常与 rollbackFor 的行为；同类内部调用不能当作事务已经开启的证据。
- 数据库回滚不恢复 Java 对象。失败后重试重新加载状态，重试写操作必须有幂等依据，不自动重试所有异常。
- 缓存失效、消息、HTTP 调用与数据库事务不是天然原子。定义提交时序、失败窗口和恢复方式；没有实际需求时不预建 Outbox 或通用重试框架。

## DAO 与事务测试

- 接入数据库时固定数据库类型和版本，用隔离测试库或 Testcontainers 验证实际 DDL、Mapper 与类型转换。内存数据库不能替代目标数据库特有语义的验收。
- DAO 测试覆盖字段往返、空条件、排序分页、唯一约束、批量边界、更新行数与版本冲突；只验证 Mock Mapper 调用不算 DAO 集成测试。
- Service 事务测试验证一个写入成功、后续操作失败后前一个写入确实未提交；使用独立读取或新事务观察结果，避免测试自身的事务回滚掩盖生产事务失效。
- 并发测试使用受控同步点观察唯一性或版本冲突，不用 sleep 等待概率事件。测试结束关闭连接、线程并清理测试数据。
- 纯 DAO 测试留在 persistence；跨 DAO 的 Service 事务测试放在所属 Server，或规模形成后再建立 integration-test。HTTP 测试留在 e2e-test。

## 自动化边界

现有 architecture-test 只检查约定包的依赖方向，包括 Controller 不访问 repository / DAO / Mapper / Entity、持久化层不依赖 Server。它不能证明 SQL 条件、Entity 不泄漏的间接数据流、事务生效、并发安全或数据映射正确。

新增 Mapper 与数据库后，先建立真实集成测试，再评估稳定 SQL 检查器。上述语义约定目前由 Review 与专项测试验证；不得在没有数据库证据时标记持久化验收通过。
