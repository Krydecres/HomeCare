package vn.homecare.catalog.controller;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.catalog.dto.response.SkillDefinitionResponse;
import vn.homecare.catalog.service.SkillCatalogService;

@RestController
@RequestMapping("/api/v1/services/skills")
public class SkillCatalogController {
    private final SkillCatalogService skillCatalogService;

    public SkillCatalogController(SkillCatalogService skillCatalogService) {
        this.skillCatalogService = skillCatalogService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public List<SkillDefinitionResponse> listSkills() {
        return skillCatalogService.listSkills();
    }
}
