package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import vn.homecare.carerecord.dto.request.CheckOutRequest;
import vn.homecare.carerecord.dto.response.VisitReportResponse;
import vn.homecare.carerecord.entity.VisitReport;

/** MapStruct mapper for VisitReport. */
@Mapper(componentModel = "spring")
public interface VisitReportMapper {

    VisitReportMapper INSTANCE = Mappers.getMapper(VisitReportMapper.class);

    VisitReportResponse toResponse(VisitReport entity);

    VisitReport toEntity(CheckOutRequest request);
}
