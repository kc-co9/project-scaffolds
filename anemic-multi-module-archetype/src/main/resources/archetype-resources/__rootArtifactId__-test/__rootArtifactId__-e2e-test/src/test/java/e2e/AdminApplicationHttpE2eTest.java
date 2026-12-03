package ${package}.e2e;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fasterxml.jackson.databind.JsonNode;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import ${package}.provider.admin.AdminApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(
        classes = AdminApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminApplicationHttpE2eTest {
    @Autowired private TestRestTemplate client;
    @Autowired private MeterRegistry meters;

    @Test
    void wrongMethodPreservesStatusAndAllowHeader() {
        ResponseEntity<JsonNode> response =
                client.exchange("/api/greetings", HttpMethod.PUT, HttpEntity.EMPTY, JsonNode.class);
        assertThat(response.getStatusCode().value()).isEqualTo(405);
        assertThat(response.getHeaders().getAllow()).contains(HttpMethod.POST);
        assertThat(response.getBody().path("code").asText()).isEqualTo("METHOD_NOT_ALLOWED");
    }

    @Test
    void unsupportedMediaTypeIsNotReportedAsInternalFailure() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN);
        ResponseEntity<JsonNode> response =
                client.postForEntity(
                        "/api/greetings", new HttpEntity<>("secret", headers), JsonNode.class);
        assertThat(response.getStatusCode().value()).isEqualTo(415);
        assertThat(response.getBody().path("code").asText()).isEqualTo("UNSUPPORTED_MEDIA_TYPE");
        assertThat(response.getBody().toString()).doesNotContain("secret");
    }

    @Test
    void missingResourceReturnsStable404() {
        ResponseEntity<JsonNode> response =
                client.getForEntity("/missing-resource", JsonNode.class);
        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().path("code").asText()).isEqualTo("NOT_FOUND");
    }

    @Test
    void malformedJsonReturnsStable400() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<JsonNode> response =
                client.postForEntity(
                        "/api/greetings", new HttpEntity<>("secret", headers), JsonNode.class);
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().path("code").asText()).isEqualTo("INVALID_REQUEST");
        assertThat(response.getBody().toString()).doesNotContain("secret");
    }

    @Test
    void requestIdIsReturnedAndHttpTimerIsRecordedWithoutExposingMetrics() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Request-Id", "client_123");
        ResponseEntity<String> response =
                client.exchange(
                        "/api/info", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getFirst("X-Request-Id")).isEqualTo("client_123");
        await().atMost(Duration.ofSeconds(3))
                .untilAsserted(
                        () -> {
                            var timer =
                                    meters.find("http.server.requests")
                                            .tag("uri", "/api/info")
                                            .timer();
                            assertThat(timer).isNotNull();
                            assertThat(timer.count()).isPositive();
                            assertThat(timer.totalTime(java.util.concurrent.TimeUnit.NANOSECONDS))
                                    .isPositive();
                        });
        assertThat(client.getForEntity("/actuator/metrics", String.class).getStatusCode().value())
                .isEqualTo(404);
    }
}
