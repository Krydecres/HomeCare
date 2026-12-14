package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import vn.homecare.carerecord.dto.request.UpdateVitalThresholdsRequest;
import vn.homecare.carerecord.dto.response.VitalThresholdsResponse;
import vn.homecare.carerecord.entity.VitalThresholds;

/** MapStruct mapper for VitalThresholds. */
@Mapper(componentModel = "spring")
public interface VitalThresholdsMapper {

    VitalThresholdsMapper INSTANCE = Mappers.getMapper(VitalThresholdsMapper.class);

    VitalThresholdsResponse toResponse(VitalThresholds entity);

    VitalThresholds toEntity(UpdateVitalThresholdsRequest request);
}
