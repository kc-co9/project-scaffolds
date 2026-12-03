package ${package}.service.server.advice;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(
        classes = ${package}.service.server.ServiceApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OpenApiTest {
    @Autowired private TestRestTemplate client;

    @Test
    void knife4jPageAndOpenApiKeepTheirOriginalProtocols() {
        var page = client.getForEntity("/doc.html", String.class);
        assertThat(page.getStatusCode().value()).isEqualTo(200);
        assertThat(page.getHeaders().getContentType().toString()).contains("text/html");
        assertThat(page.getBody()).containsIgnoringCase("knife4j");
        var specification = client.getForEntity("/v3/api-docs", JsonNode.class);
        assertThat(specification.getStatusCode().value()).isEqualTo(200);
        assertThat(specification.getBody().path("openapi").asText()).startsWith("3.");
        assertThat(specification.getBody().has("code")).isFalse();
    }
}

@ActiveProfiles("test")
@SpringBootTest(
        classes = ${package}.service.server.ServiceApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "springdoc.api-docs.enabled=false",
            "springdoc.swagger-ui.enabled=false",
            "knife4j.enable=false",
            "knife4j.production=true"
        })
class OpenApiDisabledTest {
    @Autowired private TestRestTemplate client;

    @Test
    void productionFlagsBlockTheUiAndSpecification() {
        assertThat(client.getForEntity("/doc.html", String.class).getStatusCode().value())
                .isIn(403, 404);
        assertThat(client.getForEntity("/v3/api-docs", String.class).getStatusCode().value())
                .isIn(403, 404);
    }
}
