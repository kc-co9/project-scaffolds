package ${package}.service.server.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.util.concurrent.RateLimiter;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitFilterTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void exhaustedBudgetReturns429WithoutCallingApplication() throws Exception {
        RateLimiter limiter = mock(RateLimiter.class);
        when(limiter.tryAcquire()).thenReturn(false);
        FilterChain chain = mock(FilterChain.class);
        MockHttpServletResponse response = new MockHttpServletResponse();
        new RateLimitFilter(json, true, limiter)
                .doFilter(new MockHttpServletRequest("POST", "/api/items"), response, chain);
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(json.readTree(response.getContentAsString()).path("code").asText())
                .isEqualTo("RATE_LIMITED");
        verifyNoInteractions(chain);
    }

    @Test
    void grantedPermitReachesApplicationAndGuavaActuallyEnforcesBudget() throws Exception {
        RateLimiter limiter = mock(RateLimiter.class);
        when(limiter.tryAcquire()).thenReturn(true);
        FilterChain chain = mock(FilterChain.class);
        var request = new MockHttpServletRequest("GET", "/api/items");
        var response = new MockHttpServletResponse();
        new RateLimitFilter(json, true, limiter).doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
        RateLimiter actual = RateLimiter.create(0.000001);
        assertThat(actual.tryAcquire()).isTrue();
        assertThat(actual.tryAcquire()).isFalse();
    }

    @Test
    void disabledHealthDocsAndPreflightDoNotConsumePermits() throws Exception {
        RateLimiter limiter = mock(RateLimiter.class);
        FilterChain chain = mock(FilterChain.class);
        RateLimitFilter enabled = new RateLimitFilter(json, true, limiter);
        for (String path :
                new String[] {
                    "/actuator/health", "/v3/api-docs", "/swagger-ui/index.html", "/api-other"
                }) {
            enabled.doFilter(
                    new MockHttpServletRequest("GET", path), new MockHttpServletResponse(), chain);
        }
        enabled.doFilter(
                new MockHttpServletRequest("OPTIONS", "/api/items"),
                new MockHttpServletResponse(),
                chain);
        new RateLimitFilter(json, false, limiter)
                .doFilter(
                        new MockHttpServletRequest("GET", "/api/items"),
                        new MockHttpServletResponse(),
                        chain);
        verifyNoInteractions(limiter);
        verify(chain, times(6)).doFilter(any(), any());
        assertThatThrownBy(() -> new RateLimitFilter(json, true, Double.NaN))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
