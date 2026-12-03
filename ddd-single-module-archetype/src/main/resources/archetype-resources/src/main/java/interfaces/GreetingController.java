package ${package}.interfaces;

import jakarta.validation.Valid;
import ${package}.application.GreetingService;
import ${package}.interfaces.dto.GreetingRequest;
import ${package}.interfaces.dto.GreetingResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/greetings")
public class GreetingController {
    private final GreetingService greetingService;

    public GreetingController(GreetingService greetingService) {
        this.greetingService = greetingService;
    }

    @PostMapping
    public GreetingResponse greet(@Valid @RequestBody GreetingRequest request) {
        return new GreetingResponse(greetingService.greet(request.name()));
    }
}
