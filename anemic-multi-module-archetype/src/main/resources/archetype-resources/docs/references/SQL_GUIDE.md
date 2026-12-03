# SQL 与持久化规范

本规范用于后续数据库接入；当前模板没有数据库或 SQL 自动扫描器。它不要求创建空表、Mapper 或数据库依赖。

## 所有权

贫血模板由 persistence 管理共享数据实体与 Mapper，表的业务写入规则由所属 Service 拥有；DDD 模板由 infrastructure 实现领域仓储；微服务的数据归所属服务，跨服务通过公开契约访问，不默认跨库 JOIN 或外键。

初始化 DDL 与迁移按数据拥有模块集中管理，在模块 README 中登记准确位置。尚未部署且无历史数据时维护当前结构；真实存在兼容需求才引入迁移，并记录回滚和数据保留策略。

## 编写规则

- 表、字段、索引使用一致的 snake_case 命名；明确主键、唯一约束、空值、默认值和注释。
- 每张表必须包含 `id`、`create_time`、`update_time`、`is_deleted`、`version` 五个标准字段；关联表、只追加事实表或状态表也不省略。字段定义与使用要求见下文；业务 ID 和外部编码另设字段，不复用技术主键表达业务语义。
- MyBatis 使用参数绑定，禁止用户输入参与 SQL 字符串替换；动态排序和标识符使用有限允许值映射。
- UPDATE / DELETE 必须有明确范围；覆盖动态条件为空时的行为。初始化脚本不默认删除已有库表或清空数据。
- 查询列明确；分页、批量、锁定读取定义数量上界和事务。修改实体、DDL 与 Mapper 时同步更新映射测试。
- 索引、执行计划、深分页、锁顺序、并发冲突、敏感字段与真实数据规模由 Review 和实际数据库验证。

## 标准建表字段（MySQL）

每张表统一使用以下字段，是否执行更新、删除或并发控制由业务决定，不能因此省略字段。表和字段不单独指定字符集或排序规则，继承数据库默认值。

| 字段 | 定义 | 语义 |
| --- | --- | --- |
| id | BIGINT NOT NULL AUTO_INCREMENT，主键 | 技术主键，不承载业务编码 |
| create_time | TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) | 创建时间 |
| update_time | TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) | 最后更新时间 |
| is_deleted | BIGINT NOT NULL DEFAULT 0 | 0 表示未删除，删除时写入本行主键 |
| version | BIGINT NOT NULL DEFAULT 0 | 乐观锁版本号 |

```sql
CREATE TABLE IF NOT EXISTS example (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    create_time TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_time TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    is_deleted BIGINT NOT NULL DEFAULT 0 COMMENT '删除标记：0未删除，删除时为主键',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id)
) ENGINE = InnoDB COMMENT = '示例表';
```

- 需要支持逻辑删除后重建的唯一约束，使用 `uk_` 前缀并包含 `is_deleted`，例如 `UNIQUE KEY uk_business_code (business_code, is_deleted)`；业务字段须另行定义。删除行使用各自主键作为标记，不统一写 1，避免多条历史记录冲突。
- 普通业务查询与更新包含 `is_deleted = 0`；历史或审计查询显式声明是否包含删除记录。逻辑删除不等于物理清除敏感数据。
- 乐观锁更新须同时匹配业务范围、旧 version 与未删除条件，并执行 `version = version + 1`。逻辑删除也应使用预期版本并递增；检查影响行数，0 行按用例解释为冲突、不存在或幂等结果，不一律当作成功。
- 接入 ORM 时同步配置逻辑删除值、版本插件及实体映射，用真实数据库测试验证删除后重建、历史记录唯一性和并发冲突。仅存在这五个字段不代表这些机制自动生效。
- 数据库连接和应用统一时区约定；迁移已有表前评估存量数据回填、时间精度与唯一键冲突，不直接套初始化 DDL 修改生产库。

引入检查器前用实际 SQL 语法建立正反例；正则无法证明动态 SQL 的全部执行路径。当前所有 SQL 规则为 Review-only。

DAO / Mapper / Entity 职责、写入结果与事务测试要求见 [DAO 规范](DAO_GUIDE.md)。
