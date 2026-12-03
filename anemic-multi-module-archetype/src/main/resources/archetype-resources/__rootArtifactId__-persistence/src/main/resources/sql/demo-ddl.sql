-- MySQL example only. Apply explicitly to an isolated development schema.
-- Character set and collation inherit database defaults.
CREATE TABLE IF NOT EXISTS demo_record (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    business_code VARCHAR(64) NOT NULL COMMENT '业务编码',
    create_time TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_time TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    is_deleted BIGINT NOT NULL DEFAULT 0 COMMENT '删除标记：0未删除，删除时为主键',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    PRIMARY KEY (id),
    UNIQUE KEY uk_business_code (business_code, is_deleted)
) ENGINE = InnoDB COMMENT = '可删除的 Mapper 示例表';
