package vn.homecare.catalog.service;

import java.util.List;
import vn.homecare.catalog.dto.response.SkillDefinitionResponse;

public interface SkillCatalogService {
    List<SkillDefinitionResponse> listSkills();
}
