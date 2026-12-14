package vn.homecare.report.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.report.dto.response.CaregiverPerformanceResponse;
import vn.homecare.report.entity.CaregiverPerformance;

/** CaregiverPerformance → ranking row (R-06, US-13-005). */
@Mapper(componentModel = "spring")
public interface CaregiverPerformanceMapper {

    @Mapping(target = "rank", source = "rank")
    @Mapping(target = "level", source = "performance.caregiverLevel")
    @Mapping(target = "averageRating", expression = "java(performance.averageRating())")
    @Mapping(target = "score", expression = "java(performance.score())")
    CaregiverPerformanceResponse toResponse(CaregiverPerformance performance, int rank);
}
