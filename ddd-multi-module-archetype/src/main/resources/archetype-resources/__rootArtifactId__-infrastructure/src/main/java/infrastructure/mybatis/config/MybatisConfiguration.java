package ${package}.infrastructure.mybatis.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import javax.sql.DataSource;
import org.apache.ibatis.annotations.Mapper;
import org.apache.shardingsphere.driver.api.yaml.YamlShardingSphereDataSourceFactory;
import ${package}.transformer.DemoTransformer;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ResourceLoader;

@Configuration(proxyBeanMethods = false)
@ComponentScan(basePackageClasses = DemoTransformer.class)
@MapperScan(
        basePackages = "${package}.infrastructure.mybatis",
        annotationClass = Mapper.class)
public class MybatisConfiguration {
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        interceptor.addInnerInterceptor(new BlockAttackInnerInterceptor());
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(200L);
        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }

    @Bean
    @ConfigurationProperties("app.datasource")
    public DatasourceProperties datasourceProperties() {
        return new DatasourceProperties();
    }

    @Bean(destroyMethod = "close")
    public DataSource dataSource(
            DatasourceProperties properties, ResourceLoader loader, Environment environment)
            throws Exception {
        if (!"druid".equals(properties.getMode()) && !"sharding".equals(properties.getMode())) {
            throw new IllegalArgumentException("app.datasource.mode must be druid or sharding");
        }
        if (properties.getUrl() == null
                || properties.getUrl().isBlank()
                || properties.getUsername() == null
                || properties.getUsername().isBlank()) {
            throw new IllegalArgumentException("Datasource URL and username are required");
        }
        DruidDataSource physical = new DruidDataSource();
        physical.setUrl(properties.getUrl());
        physical.setUsername(properties.getUsername());
        physical.setPassword(properties.getPassword());
        physical.setDriverClassName(properties.getDriverClassName());
        physical.setInitialSize(properties.getInitialSize());
        physical.setMinIdle(properties.getMinIdle());
        physical.setMaxActive(properties.getMaxActive());
        physical.setMaxWait(properties.getMaxWait());
        physical.setValidationQuery("SELECT 1");
        physical.setTestWhileIdle(true);
        physical.setTestOnBorrow(false);
        physical.setTestOnReturn(false);
        physical.setTimeBetweenEvictionRunsMillis(60000);
        physical.setMinEvictableIdleTimeMillis(300000);
        physical.setBreakAfterAcquireFailure(true);
        physical.setConnectionErrorRetryAttempts(0);
        physical.setFailFast(true);
        try {
            physical.init();
            // A real connection is mandatory: even initial-size=0 must not hide a broken database.
            try (var connection = physical.getConnection()) {
                if (!connection.isValid(5)) {
                    throw new IllegalStateException("Datasource validation failed");
                }
            }
            if ("druid".equals(properties.getMode())) {
                return physical;
            }
            String inlineRules = environment.getProperty("app.datasource.sharding.rules-yaml");
            byte[] yaml;
            if (inlineRules != null && !inlineRules.isBlank()) {
                yaml = inlineRules.getBytes(StandardCharsets.UTF_8);
            } else {
                String location =
                        environment.getRequiredProperty("app.datasource.sharding.config-location");
                try (var input = loader.getResource(location).getInputStream()) {
                    yaml = input.readAllBytes();
                }
            }
            return YamlShardingSphereDataSourceFactory.createDataSource(
                    Map.of("ds_0", physical), yaml);
        } catch (Exception | Error failure) {
            physical.close();
            throw failure;
        }
    }
}
