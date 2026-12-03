package ${package}.service.server.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.util.concurrent.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import ${package}.common.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Single-process aggregate API limit. Not a user quota or a distributed limit. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class RateLimitFilter extends OncePerRequestFilter {
    private final boolean enabled;
    private final RateLimiter limiter;
    private final ObjectMapper objectMapper;

    @Autowired
    public RateLimitFilter(
            ObjectMapper objectMapper,
            @Value("#[[${app.rate-limit.enabled:true}]]#") boolean enabled,
            @Value("#[[${app.rate-limit.permits-per-second:100.0}]]#") double rate) {
        this(objectMapper, enabled, createLimiter(rate));
    }

    RateLimitFilter(ObjectMapper objectMapper, boolean enabled, RateLimiter limiter) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.limiter = limiter;
    }

    private static RateLimiter createLimiter(double rate) {
        if (!Double.isFinite(rate) || rate <= 0) {
            throw new IllegalArgumentException("API rate must be finite and positive");
        }
        return RateLimiter.create(rate);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !enabled
                || "OPTIONS".equals(request.getMethod())
                || !(path.equals("/api") || path.startsWith("/api/"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (limiter.tryAcquire()) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(429);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(
                response.getOutputStream(),
                ApiResponse.failure("RATE_LIMITED", "Too many requests"));
    }
}
