package ${package}.domain.model;

/** Minimal value object: normalization and invariants stay independent of Spring. */
public record Greeting(String name) {
    public Greeting {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name must not be blank");
        }
        name = name.trim();
        if (name.length() > 50) {
            throw new IllegalArgumentException("Name must not exceed 50 characters");
        }
    }

    public String message() {
        return "Hello, " + name;
    }
}
