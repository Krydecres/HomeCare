package vn.homecare.catalog.service.impl;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.catalog.dto.response.SkillDefinitionResponse;
import vn.homecare.catalog.mapper.SkillDefinitionMapper;
import vn.homecare.catalog.repository.SkillDefinitionRepository;
import vn.homecare.catalog.service.SkillCatalogService;

@Service
public class SkillCatalogServiceImpl implements SkillCatalogService {
    private final SkillDefinitionRepository skillDefinitionRepository;
    private final SkillDefinitionMapper skillDefinitionMapper;

    public SkillCatalogServiceImpl(
            SkillDefinitionRepository skillDefinitionRepository, SkillDefinitionMapper skillDefinitionMapper) {
        this.skillDefinitionRepository = skillDefinitionRepository;
        this.skillDefinitionMapper = skillDefinitionMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SkillDefinitionResponse> listSkills() {
        return skillDefinitionRepository.findAll().stream()
                .map(skillDefinitionMapper::toResponse)
                .sorted(java.util.Comparator.comparing(SkillDefinitionResponse::name))
                .toList();
    }
}
