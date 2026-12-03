package ${package}.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import ${package}.provider.admin.AdminApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@org.springframework.test.context.ActiveProfiles("test")
@SpringBootTest(
        classes = AdminApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminApplicationE2eTest {
    @Autowired private TestRestTemplate client;

    @Test
    void httpRequestReachesServiceAndReturnsProjectName() {
        assertThat(client.getForEntity("/api/info", String.class).getStatusCodeValue())
                .isEqualTo(200);
        assertThat(client.getForObject("/api/info", String.class)).isEqualTo("${rootArtifactId}");
    }

    private ResponseEntity<JsonNode> greet(String json) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return client.postForEntity(
                "/api/greetings", new HttpEntity<>(json, headers), JsonNode.class);
    }

    @Test
    void validRequestProducesTypedSuccessResponse() {
        ResponseEntity<JsonNode> response = greet("{\"name\":\"Alice\"}");
        assertThat(response.getStatusCodeValue()).isEqualTo(200);
        assertThat(response.getBody().path("code").asText()).isEqualTo("OK");
        assertThat(response.getBody().path("data").path("greeting").asText())
                .isEqualTo("Hello, Alice");
    }

    @Test
    void blankInputProducesValidationError() {
        ResponseEntity<JsonNode> response = greet("{\"name\":\" \"}");
        assertThat(response.getStatusCodeValue()).isEqualTo(400);
        assertThat(response.getBody().path("code").asText()).isEqualTo("INVALID_REQUEST");
    }

    @Test
    void reservedNameProducesStableBusinessError() {
        ResponseEntity<JsonNode> response = greet("{\"name\":\"system\"}");
        assertThat(response.getStatusCodeValue()).isEqualTo(409);
        assertThat(response.getBody().path("code").asText()).isEqualTo("NAME_RESERVED");
    }
}
