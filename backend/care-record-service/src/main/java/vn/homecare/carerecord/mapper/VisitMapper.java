package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import vn.homecare.carerecord.dto.response.VisitResponse;
import vn.homecare.carerecord.entity.Visit;

/** MapStruct mapper for Visit. */
@Mapper(componentModel = "spring")
public interface VisitMapper {

    VisitMapper INSTANCE = Mappers.getMapper(VisitMapper.class);

    VisitResponse toResponse(Visit entity);
}
