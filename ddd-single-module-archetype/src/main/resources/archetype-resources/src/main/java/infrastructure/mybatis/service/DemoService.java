package ${package}.infrastructure.mybatis.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import ${package}.infrastructure.mybatis.entity.DemoEntity;
import ${package}.infrastructure.mybatis.mapper.DemoMapper;
import ${package}.model.dto.DemoRecordDto;
import ${package}.transformer.DemoTransformer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Removable persistence service example, not a DDD domain or application service. */
@RequiredArgsConstructor
@Service
public class DemoService extends BaseService<DemoMapper, DemoEntity> {
    private final DemoTransformer transformer;

    @Transactional(rollbackFor = Exception.class)
    public Long create(String businessCode) {
        if (businessCode == null || businessCode.isBlank() || businessCode.length() > 64) {
            throw new IllegalArgumentException("Business code must contain 1 to 64 characters");
        }
        DemoEntity entity = new DemoEntity();
        entity.setBusinessCode(businessCode.trim());
        if (!save(entity)) {
            throw new IllegalStateException("Demo record was not inserted");
        }
        return entity.getId();
    }

    public Optional<DemoRecordDto> findActiveDtoByBusinessCode(String businessCode) {
        return findActiveByBusinessCode(businessCode).map(transformer::toDto);
    }

    public Optional<DemoEntity> findActiveByBusinessCode(String businessCode) {
        if (businessCode == null || businessCode.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(baseMapper.findActiveByBusinessCode(businessCode.trim()));
    }
}
