package ${package}.provider.app.dto.response;

public class GreetingResponse {
    private final String greeting;

    public GreetingResponse(String greeting) {
        this.greeting = greeting;
    }

    public String getGreeting() {
        return greeting;
    }
}
