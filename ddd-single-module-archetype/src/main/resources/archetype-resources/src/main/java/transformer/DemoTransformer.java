package ${package}.transformer;

import ${package}.infrastructure.mybatis.entity.DemoEntity;
import ${package}.model.dto.DemoRecordDto;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DemoTransformer {
    DemoRecordDto toDto(DemoEntity entity);
}
