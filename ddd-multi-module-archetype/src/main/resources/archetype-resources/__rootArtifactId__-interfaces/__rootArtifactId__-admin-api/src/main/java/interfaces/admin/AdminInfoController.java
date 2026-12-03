package ${package}.interfaces.admin;

import ${package}.application.ProjectInfoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminInfoController {
    private final ProjectInfoService service = new ProjectInfoService();

    @GetMapping("/api/info")
    public String info() {
        return service.name();
    }
}
