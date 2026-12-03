package ${package}.infrastructure.mybatis.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.util.Collection;
import ${package}.infrastructure.mybatis.entity.BaseEntity;
import org.springframework.transaction.annotation.Transactional;

/** Persistence operations only; business orchestration stays in the owning application service. */
public class BaseService<M extends BaseMapper<T>, T extends BaseEntity> extends ServiceImpl<M, T> {
    public LambdaQueryWrapper<T> getQueryWrapper() {
        return Wrappers.lambdaQuery();
    }

    public LambdaUpdateWrapper<T> getUpdateWrapper() {
        return Wrappers.lambdaUpdate();
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean saveBatchIgnoreEmpty(Collection<T> entities) {
        return entities != null && !entities.isEmpty() && saveBatch(entities);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean saveOrUpdateBatchIgnoreEmpty(Collection<T> entities) {
        return entities != null && !entities.isEmpty() && saveOrUpdateBatch(entities);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean updateBatchByIdIgnoreEmpty(Collection<T> entities) {
        return entities != null && !entities.isEmpty() && updateBatchById(entities);
    }

    public boolean isExist(Wrapper<T> query) {
        return baseMapper.exists(query);
    }
}
