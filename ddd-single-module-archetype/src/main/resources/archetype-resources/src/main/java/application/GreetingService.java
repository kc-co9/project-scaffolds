package ${package}.application;

import ${package}.domain.model.Greeting;
import org.springframework.stereotype.Service;

@Service
public class GreetingService {
    public String greet(String name) {
        return new Greeting(name).message();
    }
}
