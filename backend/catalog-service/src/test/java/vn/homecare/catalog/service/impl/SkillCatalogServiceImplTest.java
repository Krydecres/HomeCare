package vn.homecare.catalog.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.homecare.catalog.dto.response.SkillDefinitionResponse;
import vn.homecare.catalog.entity.SkillDefinition;
import vn.homecare.catalog.mapper.SkillDefinitionMapper;
import vn.homecare.catalog.repository.SkillDefinitionRepository;

class SkillCatalogServiceImplTest {
    @Test
    void returnsSortedSkillsFromTheSharedCatalog() {
        var repository = mock(SkillDefinitionRepository.class);
        var mapper = mock(SkillDefinitionMapper.class);
        var basic = new SkillDefinition("BASIC_ADL", "Chăm sóc cơ bản", false);
        var medical = new SkillDefinition("POST_OP_WOUND", "Thay băng", true);
        when(repository.findAll()).thenReturn(List.of(medical, basic));
        when(mapper.toResponse(basic)).thenReturn(new SkillDefinitionResponse("BASIC_ADL", "Chăm sóc cơ bản", false));
        when(mapper.toResponse(medical)).thenReturn(new SkillDefinitionResponse("POST_OP_WOUND", "Thay băng", true));

        var skills = new SkillCatalogServiceImpl(repository, mapper).listSkills();

        assertEquals(
                List.of("BASIC_ADL", "POST_OP_WOUND"),
                skills.stream().map(SkillDefinitionResponse::skillCode).toList());
    }
}
