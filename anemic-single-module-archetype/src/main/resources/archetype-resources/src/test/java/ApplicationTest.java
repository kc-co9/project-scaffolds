package ${package};

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApplicationTest {
    @Autowired private TestRestTemplate client;

    @Test
    void greetingDelegatesToService() {
        var response =
                client.postForEntity("/api/greetings", Map.of("name", " Alice "), String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).contains("Hello, Alice");
    }

    @Test
    void blankNameIsRejected() {
        var response = client.postForEntity("/api/greetings", Map.of("name", " "), String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void healthEndpointIsAvailable() {
        var response = client.getForEntity("/actuator/health", String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).contains("UP");
    }
}
