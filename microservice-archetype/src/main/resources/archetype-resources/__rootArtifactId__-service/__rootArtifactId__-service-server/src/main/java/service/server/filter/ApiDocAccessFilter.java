package ${package}.service.server.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Block documentation resources when production documentation switches are disabled. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 15)
public class ApiDocAccessFilter extends OncePerRequestFilter {
    private final boolean enabled;

    public ApiDocAccessFilter(
            @Value("#[[${springdoc.api-docs.enabled:true}]]#") boolean specification,
            @Value("#[[${knife4j.enable:true}]]#") boolean ui,
            @Value("#[[${knife4j.production:false}]]#") boolean production) {
        this.enabled = specification && ui && !production;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean documentation =
                path.equals("/doc.html")
                        || path.startsWith("/v3/api-docs")
                        || path.startsWith("/swagger-ui")
                        || path.startsWith("/webjars/");
        if (!enabled && documentation) {
            response.setStatus(404);
            return;
        }
        chain.doFilter(request, response);
    }
}
