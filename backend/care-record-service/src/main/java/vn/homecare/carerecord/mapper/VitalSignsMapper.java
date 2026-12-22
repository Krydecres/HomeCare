package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.carerecord.dto.request.RecordVitalSignsRequest;
import vn.homecare.carerecord.dto.response.VitalSignsResponse;
import vn.homecare.carerecord.entity.VitalSigns;

@Mapper(componentModel = "spring")
public interface VitalSignsMapper {

    @Mapping(target = "visitId", source = "visit.id")
    VitalSignsResponse toResponse(VitalSigns entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "visit", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    VitalSigns toEntity(RecordVitalSignsRequest request);
}
