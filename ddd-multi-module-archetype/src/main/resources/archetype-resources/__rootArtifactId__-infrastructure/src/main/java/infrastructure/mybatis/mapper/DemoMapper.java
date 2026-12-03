package ${package}.infrastructure.mybatis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import ${package}.infrastructure.mybatis.entity.DemoEntity;

@Mapper
public interface DemoMapper extends BaseMapper<DemoEntity> {
    /** Returns an active record, or null when no record exists. */
    DemoEntity findActiveByBusinessCode(@Param("businessCode") String businessCode);
}
