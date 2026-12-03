package ${package}.provider.admin.service;

import org.springframework.stereotype.Service;

@Service
public class ProjectInfoService {
    public String name() {
        return "${rootArtifactId}";
    }
}
