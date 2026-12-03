package ${package}.infrastructure.mybatis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.alibaba.druid.pool.DruidDataSource;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.util.List;
import javax.sql.DataSource;
import org.apache.ibatis.annotations.Mapper;
import ${package}.infrastructure.mybatis.config.DatasourceProperties;
import ${package}.infrastructure.mybatis.config.MybatisConfiguration;
import ${package}.infrastructure.mybatis.entity.BaseEntity;
import ${package}.infrastructure.mybatis.entity.DemoEntity;
import ${package}.infrastructure.mybatis.mapper.DemoMapper;
import ${package}.infrastructure.mybatis.service.BaseService;
import ${package}.infrastructure.mybatis.service.DemoService;
import ${package}.model.dto.DemoRecordDto;
import ${package}.transformer.DemoTransformer;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(
        classes = PersistenceTest.TestApplication.class,
        properties = {
            "app.datasource.url=jdbc:h2:mem:persistence_probe;DB_CLOSE_DELAY=-1",
            "app.datasource.username=sa",
            "app.datasource.password=",
            "app.datasource.driver-class-name=org.h2.Driver"
        })
class PersistenceTest {
    @Configuration(proxyBeanMethods = false)
    @TestComponent
    @EnableAutoConfiguration
    @Import({MybatisConfiguration.class, DemoService.class})
    @ComponentScan(basePackageClasses = {DemoService.class, DemoTransformer.class})
    static class TestApplication {
        @Bean
        ProbeService probeService() {
            return new ProbeService();
        }
    }

    public static class ProbeService extends BaseService<ProbeMapper, ProbeEntity> {}

    @TableName("persistence_probe")
    public static class ProbeEntity extends BaseEntity {}

    @Autowired private org.springframework.core.env.Environment environment;
    @Autowired private DemoTransformer demoTransformer;
    @Autowired private DemoMapper demoMapper;
    @Autowired private DemoService demoService;
    @Autowired private ProbeMapper mapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private DataSource dataSource;
    @Autowired private ProbeService service;

    @Test
    void generatedSqlHonorsVersionDeletionAndWriteGuard() {
        assertThat(dataSource).isInstanceOf(DruidDataSource.class);
        DruidDataSource pool = (DruidDataSource) dataSource;
        assertThat(pool.getUrl()).startsWith("jdbc:h2:");
        assertThat(pool.getMaxActive()).isEqualTo(20);
        MybatisConfiguration configuration = new MybatisConfiguration();
        var missing = new DatasourceProperties();
        assertThatThrownBy(
                        () ->
                                configuration.dataSource(
                                        missing,
                                        new org.springframework.core.io.DefaultResourceLoader(),
                                        new org.springframework.mock.env.MockEnvironment()))
                .isInstanceOf(IllegalArgumentException.class);
        missing.setMode("typo");
        assertThatThrownBy(
                        () ->
                                configuration.dataSource(
                                        missing,
                                        new org.springframework.core.io.DefaultResourceLoader(),
                                        new org.springframework.mock.env.MockEnvironment()))
                .isInstanceOf(IllegalArgumentException.class);
        var sharding = new DatasourceProperties();
        sharding.setMode("sharding");
        sharding.setUrl("jdbc:h2:mem:sharding_demo;DB_CLOSE_DELAY=-1");
        sharding.setUsername("sa");
        sharding.setPassword("");
        sharding.setDriverClassName("org.h2.Driver");
        try {
            var physical =
                    new org.springframework.jdbc.datasource.DriverManagerDataSource(
                            sharding.getUrl(), "sa", "");
            new JdbcTemplate(physical).execute("CREATE TABLE demo_route (id BIGINT PRIMARY KEY)");
            DataSource routed =
                    configuration.dataSource(
                            sharding,
                            new org.springframework.core.io.DefaultResourceLoader(),
                            environment);
            try {
                var routedJdbc = new JdbcTemplate(routed);
                assertThat(routedJdbc.update("INSERT INTO demo_route (id) VALUES (1)"))
                        .isEqualTo(1);
                assertThat(routedJdbc.queryForObject("SELECT COUNT(*) FROM demo_route", Long.class))
                        .isEqualTo(1L);
            } finally {
                ((AutoCloseable) routed).close();
            }
        } catch (Exception error) {
            throw new AssertionError("ShardingSphere with Druid must route SQL", error);
        }
        jdbc.execute(
                "CREATE TABLE demo_record (id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,"
                        + " business_code VARCHAR(64) NOT NULL, create_time TIMESTAMP(3) DEFAULT"
                        + " CURRENT_TIMESTAMP NOT NULL, update_time TIMESTAMP(3) DEFAULT"
                        + " CURRENT_TIMESTAMP NOT NULL, is_deleted BIGINT DEFAULT 0 NOT NULL, version"
                        + " BIGINT DEFAULT 0 NOT NULL, UNIQUE (business_code, is_deleted))");
        assertThat(AopUtils.isAopProxy(demoService)).isTrue();
        assertThatThrownBy(() -> demoService.create(" "))
                .isInstanceOf(IllegalArgumentException.class);
        Long serviceId = demoService.create(" service-code ");
        assertThat(demoService.findActiveByBusinessCode("service-code")).isPresent();
        DemoRecordDto mapped =
                demoService.findActiveDtoByBusinessCode("service-code").orElseThrow();
        assertThat(mapped.businessCode()).isEqualTo("service-code");
        assertThat(mapped.id()).isEqualTo(serviceId);
        assertThat(demoTransformer.toDto(demoService.getById(serviceId)).version()).isZero();
        assertThat(demoService.getById(serviceId).getBusinessCode()).isEqualTo("service-code");
        assertThatThrownBy(() -> demoService.create("service-code"))
                .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
        assertThat(demoService.count()).isEqualTo(1L);
        assertThat(demoService.removeById(serviceId)).isTrue();
        assertThat(demoService.findActiveByBusinessCode("service-code")).isEmpty();
        assertThat(demoService.findActiveByBusinessCode(null)).isEmpty();
        assertThat(demoService.create("service-code")).isNotEqualTo(serviceId);
        var demo = new DemoEntity();
        demo.setBusinessCode("sample-code");
        assertThat(demoMapper.insert(demo)).isEqualTo(1);
        var found = demoMapper.findActiveByBusinessCode("sample-code");
        assertThat(found.getId()).isEqualTo(demo.getId());
        assertThat(found.getCreateTime()).isNotNull();
        assertThat(found.getVersion()).isZero();
        assertThat(demoMapper.findActiveByBusinessCode("' OR 1=1 --")).isNull();
        assertThat(demoMapper.deleteById(demo.getId())).isEqualTo(1);
        assertThat(demoMapper.findActiveByBusinessCode("sample-code")).isNull();
        var recreated = new DemoEntity();
        recreated.setBusinessCode("sample-code");
        assertThat(demoMapper.insert(recreated)).isEqualTo(1);
        assertThat(demoMapper.findActiveByBusinessCode("sample-code").getId())
                .isEqualTo(recreated.getId());
        jdbc.execute(
                "CREATE TABLE persistence_probe (id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY"
                        + " KEY, create_time TIMESTAMP(3) DEFAULT CURRENT_TIMESTAMP NOT NULL,"
                        + " update_time TIMESTAMP(3) DEFAULT CURRENT_TIMESTAMP NOT NULL, is_deleted"
                        + " BIGINT DEFAULT 0 NOT NULL, version BIGINT DEFAULT 0 NOT NULL)");
        assertThat(AopUtils.isAopProxy(service)).isTrue();
        assertThat(service.saveBatchIgnoreEmpty(null)).isFalse();
        assertThat(service.saveBatchIgnoreEmpty(List.of())).isFalse();
        assertThat(service.saveOrUpdateBatchIgnoreEmpty(List.of())).isFalse();
        assertThat(service.updateBatchByIdIgnoreEmpty(List.of())).isFalse();
        ProbeEntity batch = new ProbeEntity();
        assertThat(service.saveBatchIgnoreEmpty(List.of(batch))).isTrue();
        assertThat(service.isExist(service.getQueryWrapper().eq(BaseEntity::getId, batch.getId())))
                .isTrue();
        ProbeEntity batchUpdate = service.getById(batch.getId());
        assertThat(service.updateBatchByIdIgnoreEmpty(List.of(batchUpdate))).isTrue();
        ProbeEntity batchUpsert = service.getById(batch.getId());
        assertThat(service.saveOrUpdateBatchIgnoreEmpty(List.of(batchUpsert))).isTrue();
        ProbeEntity rolledBack = new ProbeEntity();
        rolledBack.setId(batch.getId() + 1000L);
        ProbeEntity duplicate = new ProbeEntity();
        duplicate.setId(batch.getId());
        assertThatThrownBy(() -> service.saveBatchIgnoreEmpty(List.of(rolledBack, duplicate)))
                .isInstanceOf(RuntimeException.class);
        assertThat(service.getById(rolledBack.getId())).isNull();
        assertThat(service.removeById(batch.getId())).isTrue();
        assertThat(service.isExist(service.getQueryWrapper().eq(BaseEntity::getId, batch.getId())))
                .isFalse();
        ProbeEntity entity = new ProbeEntity();
        assertThat(mapper.insert(entity)).isEqualTo(1);
        assertThat(entity.getId()).isPositive();
        ProbeEntity stale = mapper.selectById(entity.getId());
        ProbeEntity current = mapper.selectById(entity.getId());
        assertThat(current.getCreateTime()).isNotNull();
        assertThat(mapper.updateById(current)).isEqualTo(1);
        assertThat(current.getVersion()).isEqualTo(1L);
        assertThat(mapper.updateById(stale)).isZero();
        assertThatThrownBy(
                        () ->
                                mapper.update(
                                        null, Wrappers.<ProbeEntity>update().set("version", 9L)))
                .isInstanceOf(RuntimeException.class);
        assertThat(mapper.selectById(entity.getId()).getVersion()).isEqualTo(1L);
        assertThat(mapper.deleteById(entity.getId())).isEqualTo(1);
        assertThat(mapper.selectById(entity.getId())).isNull();
        assertThat(
                        jdbc.queryForObject(
                                "SELECT is_deleted FROM persistence_probe WHERE id = ?",
                                Long.class,
                                entity.getId()))
                .isEqualTo(entity.getId());
    }
}

@Mapper
interface ProbeMapper extends BaseMapper<PersistenceTest.ProbeEntity> {}
