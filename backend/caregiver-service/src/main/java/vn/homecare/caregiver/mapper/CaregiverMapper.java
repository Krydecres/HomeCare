package vn.homecare.caregiver.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.caregiver.dto.response.CaregiverProfileResponse;
import vn.homecare.caregiver.dto.response.WorkHistoryResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverSkill;
import vn.homecare.caregiver.entity.WorkHistory;

@Mapper(componentModel = "spring")
public interface CaregiverMapper {
    @Mapping(target = "caregiverType", expression = "java(caregiver.getCaregiverType().name())")
    @Mapping(target = "status", expression = "java(caregiver.getStatus().name())")
    @Mapping(target = "level", expression = "java(caregiver.getLevel().name())")
    @Mapping(target = "skills", expression = "java(skills.stream().map(CaregiverSkill::getSkillCode).toList())")
    @Mapping(
            target = "skillSources",
            expression =
                    "java(skills.stream().collect(java.util.stream.Collectors.toMap(CaregiverSkill::getSkillCode, skill -> skill.getSource().name())))")
    @Mapping(target = "languages", expression = "java(java.util.Arrays.asList(caregiver.getLanguages()))")
    @Mapping(
            target = "workHistory",
            expression = "java(workHistory.stream().map(this::toWorkHistoryResponse).toList())")
    CaregiverProfileResponse toProfile(Caregiver caregiver, List<CaregiverSkill> skills, List<WorkHistory> workHistory);

    @Mapping(target = "status", source = "verified")
    @Mapping(target = "hasEvidence", expression = "java(workHistory.getDocumentKey() != null)")
    WorkHistoryResponse toWorkHistoryResponse(WorkHistory workHistory);
}
