package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import vn.homecare.carerecord.dto.response.VisitResponse;
import vn.homecare.carerecord.entity.Visit;

@Mapper(componentModel = "spring")
public interface VisitMapper {

    VisitResponse toResponse(Visit entity);
}
