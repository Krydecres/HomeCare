package vn.homecare.catalog.mapper;

import org.mapstruct.Mapper;
import vn.homecare.catalog.dto.response.SkillDefinitionResponse;
import vn.homecare.catalog.entity.SkillDefinition;

@Mapper(componentModel = "spring")
public interface SkillDefinitionMapper {
    SkillDefinitionResponse toResponse(SkillDefinition skill);
}
