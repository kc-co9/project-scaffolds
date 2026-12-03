package ${package}.provider.admin.controller;

import jakarta.validation.Valid;
import ${package}.common.ApiResponse;
import ${package}.provider.admin.dto.request.GreetingRequest;
import ${package}.provider.admin.dto.response.GreetingResponse;
import ${package}.provider.admin.service.GreetingService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GreetingController {
    private final GreetingService service;

    public GreetingController(GreetingService service) {
        this.service = service;
    }

    @PostMapping("/api/greetings")
    public ApiResponse<GreetingResponse> greet(@Valid @RequestBody GreetingRequest request) {
        return ApiResponse.success(new GreetingResponse(service.greet(request.getName())));
    }
}
