package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.carerecord.dto.request.UpdateVitalThresholdsRequest;
import vn.homecare.carerecord.dto.response.VitalThresholdsResponse;
import vn.homecare.carerecord.entity.VitalThresholds;

@Mapper(componentModel = "spring")
public interface VitalThresholdsMapper {

    VitalThresholdsResponse toResponse(VitalThresholds entity);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    VitalThresholds toEntity(UpdateVitalThresholdsRequest request);
}
