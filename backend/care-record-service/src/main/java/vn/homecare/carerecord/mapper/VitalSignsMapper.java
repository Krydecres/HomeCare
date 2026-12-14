package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import vn.homecare.carerecord.dto.request.RecordVitalSignsRequest;
import vn.homecare.carerecord.dto.response.VitalSignsResponse;
import vn.homecare.carerecord.entity.VitalSigns;

/** MapStruct mapper for VitalSigns. */
@Mapper(componentModel = "spring")
public interface VitalSignsMapper {

    VitalSignsMapper INSTANCE = Mappers.getMapper(VitalSignsMapper.class);

    VitalSignsResponse toResponse(VitalSigns entity);

    VitalSigns toEntity(RecordVitalSignsRequest request);
}
