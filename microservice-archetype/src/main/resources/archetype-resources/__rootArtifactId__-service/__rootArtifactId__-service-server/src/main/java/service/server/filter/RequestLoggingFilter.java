package ${package}.service.server.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger LOG = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String supplied = request.getHeader("X-Request-Id");
        String requestId =
                supplied != null && supplied.matches("[A-Za-z0-9_-]{1,64}")
                        ? supplied
                        : UUID.randomUUID().toString();
        long started = System.nanoTime();
        String previousRequestId = MDC.get("requestId");
        MDC.put("requestId", requestId);
        response.setHeader("X-Request-Id", requestId);
        boolean failed = false;
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException | Error error) {
            failed = true;
            throw error;
        } finally {
            try {
                // Only framework route templates: raw URIs and query strings can contain secrets.
                Object route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
                int status = failed ? 500 : response.getStatus();
                LOG.info(
                        "HTTP method={} route={} status={} rtMs={} asyncStarted={}",
                        request.getMethod(),
                        route == null ? "UNMATCHED" : route,
                        status,
                        (System.nanoTime() - started) / 1_000_000.0,
                        request.isAsyncStarted());
            } finally {
                if (previousRequestId == null) MDC.remove("requestId");
                else MDC.put("requestId", previousRequestId);
            }
        }
    }
}
