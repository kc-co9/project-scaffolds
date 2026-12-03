package ${package}.infrastructure.mybatis.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

/** Removable persistence example; never expose this entity as an HTTP response. */
@Getter
@Setter
@TableName("demo_record")
public class DemoEntity extends BaseEntity {
    @TableField("business_code")
    private String businessCode;
}
