package vn.homecare.carerecord.mapper;

import org.springframework.stereotype.Component;
import vn.homecare.carerecord.dto.request.UpsertCarePlanRequest;
import vn.homecare.carerecord.dto.response.CarePlanResponse;
import vn.homecare.carerecord.entity.CarePlan;
import vn.homecare.carerecord.entity.CarePlanStatus;

/** Manual mapper for CarePlan (MapStruct unavailable on Java 25). */
@Component
public class CarePlanMapperImpl implements CarePlanMapper {

    @Override
    public CarePlanResponse toResponse(CarePlan entity) {
        return new CarePlanResponse(
                entity.getCareRecipientId(),
                entity.getPlanVersion(),
                entity.getStatus().name(),
                entity.getApprovedByCustomerAt());
    }

    @Override
    public CarePlan toEntity(UpsertCarePlanRequest request) {
        return new CarePlan(
                null, request.planVersion(), CarePlanStatus.valueOf(request.status()), request.approvedByCustomerAt());
    }
}
