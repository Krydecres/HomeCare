package vn.homecare.carerecord.mapper;

import org.springframework.stereotype.Component;
import vn.homecare.carerecord.dto.response.VisitResponse;
import vn.homecare.carerecord.entity.Visit;

/** Manual mapper for Visit. */
@Component
public class VisitMapperImpl implements VisitMapper {

    @Override
    public VisitResponse toResponse(Visit entity) {
        return new VisitResponse(
                entity.getId(),
                entity.getShiftId(),
                entity.getCaregiverId(),
                entity.getCarePlanVersion(),
                entity.getStatus(),
                entity.getEnRouteAt(),
                entity.getCheckinAt(),
                entity.getCheckoutAt(),
                entity.getIdempotencyKey());
    }
}
