package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;
import vn.homecare.carerecord.dto.request.UpsertCarePlanRequest;
import vn.homecare.carerecord.dto.response.CarePlanResponse;
import vn.homecare.carerecord.entity.CarePlan;

/** MapStruct mapper for CarePlan (NM-0215 style). */
@Mapper(componentModel = "spring")
public interface CarePlanMapper {

    CarePlanMapper INSTANCE = Mappers.getMapper(CarePlanMapper.class);

    @Mapping(target = "careRecipientId", source = "careRecipientId")
    @Mapping(target = "planVersion", source = "planVersion")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "approvedByCustomerAt", source = "approvedByCustomerAt")
    CarePlanResponse toResponse(CarePlan entity);

    CarePlan toEntity(UpsertCarePlanRequest request);
}
