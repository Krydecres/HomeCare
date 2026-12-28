package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.carerecord.dto.request.UpsertCarePlanRequest;
import vn.homecare.carerecord.dto.response.CarePlanResponse;
import vn.homecare.carerecord.entity.CarePlan;

@Mapper(componentModel = "spring")
public interface CarePlanMapper {

    @Mapping(target = "status", source = "status")
    @Mapping(target = "tasks", ignore = true)
    CarePlanResponse toResponse(CarePlan entity);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    CarePlan toEntity(UpsertCarePlanRequest request);
}
