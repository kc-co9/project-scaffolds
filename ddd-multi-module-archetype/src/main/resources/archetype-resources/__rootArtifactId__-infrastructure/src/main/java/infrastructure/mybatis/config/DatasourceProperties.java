package ${package}.infrastructure.mybatis.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DatasourceProperties {
    private String mode = "druid";
    private String url;
    private String username;
    private String password;
    private String driverClassName = "com.mysql.cj.jdbc.Driver";
    private int initialSize = 1;
    private int minIdle = 1;
    private int maxActive = 20;
    private long maxWait = 30000;
}
