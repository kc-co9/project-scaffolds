package ${package}.service.server.interfaces;

import ${package}.service.facade.ProjectInfoFacade;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProjectInfoController implements ProjectInfoFacade {
    @Override
    @GetMapping("/api/info")
    public String name() {
        return "${rootArtifactId}";
    }
}
