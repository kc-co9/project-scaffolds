package ${package}.management;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(
        classes = ManagementApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ManagementApplicationTest {
    @Autowired private TestRestTemplate client;

    @Test
    void healthEndpointIsAvailable() {
        assertThat(client.getForEntity("/actuator/health", String.class).getStatusCodeValue())
                .isEqualTo(200);
        assertThat(client.getForObject("/actuator/health", String.class)).contains("UP");
    }
}
