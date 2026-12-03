package ${package}.provider.admin.service;

import ${package}.common.BusinessException;
import org.springframework.stereotype.Service;

@Service
public class GreetingService {
    public String greet(String name) {
        String normalized = name.trim();
        // Demonstration policy only: replace with the owning use case's actual rules.
        if ("system".equalsIgnoreCase(normalized)) {
            throw new BusinessException("NAME_RESERVED", "Name is reserved");
        }
        return "Hello, " + normalized;
    }
}
