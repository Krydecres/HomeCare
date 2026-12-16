package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.carerecord.dto.request.CheckOutRequest;
import vn.homecare.carerecord.dto.response.VisitReportResponse;
import vn.homecare.carerecord.entity.VisitReport;

@Mapper(componentModel = "spring")
public interface VisitReportMapper {

    @Mapping(target = "visitId", source = "visit.id")
    VisitReportResponse toResponse(VisitReport entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "visit", ignore = true)
    @Mapping(target = "sentAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    VisitReport toEntity(CheckOutRequest request);
}
