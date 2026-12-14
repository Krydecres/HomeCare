package vn.homecare.incident.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import vn.homecare.incident.dto.request.StartWelfareCheckRequest;
import vn.homecare.incident.dto.response.WelfareCheckResponse;
import vn.homecare.incident.entity.WelfareCheck;

/** MapStruct mapper for WelfareCheck. */
@Mapper(componentModel = "spring")
public interface WelfareCheckMapper {

    WelfareCheckMapper INSTANCE = Mappers.getMapper(WelfareCheckMapper.class);

    WelfareCheckResponse toResponse(WelfareCheck entity);

    WelfareCheck toEntity(StartWelfareCheckRequest request);
}
