package ${package}.provider.admin.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestLoggingFilterTest {
    @Test
    void failureLogs500AndRtWithoutSensitiveInputAndRestoresMdc() {
        var logger =
                (ch.qos.logback.classic.Logger)
                        org.slf4j.LoggerFactory.getLogger(RequestLoggingFilter.class);
        var appender =
                new ch.qos.logback.core.read.ListAppender<
                        ch.qos.logback.classic.spi.ILoggingEvent>();
        appender.start();
        logger.addAppender(appender);
        MDC.put("requestId", "outer");
        try {
            var request = new MockHttpServletRequest("GET", "/secret-token");
            request.setQueryString("password=secret");
            request.setAttribute(
                    org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,
                    "/items/{id}");
            request.addHeader("X-Request-Id", "inner");
            var response = new MockHttpServletResponse();
            assertThatThrownBy(
                            () ->
                                    new RequestLoggingFilter()
                                            .doFilter(
                                                    request,
                                                    response,
                                                    (req, res) -> {
                                                        throw new ServletException("secret");
                                                    }))
                    .isInstanceOf(ServletException.class);
            assertThat(appender.list).hasSize(1);
            String message = appender.list.get(0).getFormattedMessage();
            assertThat(message)
                    .contains("route=/items/{id}", "status=500", "rtMs=")
                    .doesNotContain("secret", "password");
            double rt = Double.parseDouble(message.split("rtMs=")[1].split(" ")[0]);
            assertThat(rt).isGreaterThanOrEqualTo(0);
            assertThat(MDC.get("requestId")).isEqualTo("outer");
        } finally {
            MDC.remove("requestId");
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void validIdIsReturnedAndMdcIsCleared() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/info");
        request.addHeader("X-Request-Id", "client_123");
        var response = new MockHttpServletResponse();
        new RequestLoggingFilter()
                .doFilter(
                        request,
                        response,
                        (req, res) -> assertThat(MDC.get("requestId")).isEqualTo("client_123"));
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("client_123");
        assertThat(MDC.get("requestId")).isNull();
    }

    @Test
    void invalidOrMissingIdIsReplacedAndMdcIsClearedOnFailure() {
        for (String id : new String[] {null, "bad id", "a".repeat(65), "bad\r\nvalue"}) {
            var request = new MockHttpServletRequest("GET", "/api/info");
            if (id != null) request.addHeader("X-Request-Id", id);
            var response = new MockHttpServletResponse();
            assertThatThrownBy(
                            () ->
                                    new RequestLoggingFilter()
                                            .doFilter(
                                                    request,
                                                    response,
                                                    (req, res) -> {
                                                        assertThat(MDC.get("requestId"))
                                                                .isEqualTo(
                                                                        response.getHeader(
                                                                                "X-Request-Id"));
                                                        throw new ServletException("expected");
                                                    }))
                    .isInstanceOf(ServletException.class)
                    .hasMessage("expected");
            assertThat(response.getHeader("X-Request-Id"))
                    .matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
            assertThat(MDC.get("requestId")).isNull();
        }
    }
}
