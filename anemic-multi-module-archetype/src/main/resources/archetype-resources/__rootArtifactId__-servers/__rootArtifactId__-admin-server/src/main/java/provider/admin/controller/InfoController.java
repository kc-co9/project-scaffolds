package ${package}.provider.admin.controller;

import ${package}.provider.admin.service.ProjectInfoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InfoController {
    private final ProjectInfoService service;

    public InfoController(ProjectInfoService service) {
        this.service = service;
    }

    @GetMapping("/api/info")
    public String info() {
        return service.name();
    }
}
