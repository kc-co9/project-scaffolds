package ${package}.infrastructure.mybatis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.Version;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Persistence metadata only; timestamps are maintained by the database. */
@Getter
@Setter
public class BaseEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("create_time")
    private Instant createTime;

    @TableField("update_time")
    private Instant updateTime;

    @TableLogic(value = "0", delval = "id")
    @TableField("is_deleted")
    private Long isDeleted = 0L;

    @Version
    @TableField("version")
    private Long version = 0L;
}
