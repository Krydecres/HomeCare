package vn.homecare.incident.mapper;

import org.mapstruct.Mapper;
import vn.homecare.incident.dto.request.StartWelfareCheckRequest;
import vn.homecare.incident.dto.response.WelfareCheckResponse;
import vn.homecare.incident.entity.WelfareCheck;

@Mapper(componentModel = "spring")
public interface WelfareCheckMapper {

    WelfareCheckResponse toResponse(WelfareCheck entity);

    WelfareCheck toEntity(StartWelfareCheckRequest request);
}
