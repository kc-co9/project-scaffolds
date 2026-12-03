package ${package}.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GreetingRequest(@NotBlank @Size(max = 50) String name) {}
