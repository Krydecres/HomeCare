package vn.homecare.incident.mapper;

import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.homecare.incident.dto.request.StartWelfareCheckRequest;
import vn.homecare.incident.dto.response.WelfareCheckResponse;
import vn.homecare.incident.entity.WelfareCheck;
import vn.homecare.incident.entity.WelfareCheckStatus;

/** Manual mapper for WelfareCheck. */
@Component
public class WelfareCheckMapperImpl implements WelfareCheckMapper {

    @Override
    public WelfareCheckResponse toResponse(WelfareCheck entity) {
        return new WelfareCheckResponse(
                entity.getId(),
                entity.getCareRecipientId(),
                entity.getReason(),
                entity.getStatus().name(),
                entity.getAssigneeId(),
                entity.getResultNote(),
                entity.getCreatedAt());
    }

    @Override
    public WelfareCheck toEntity(StartWelfareCheckRequest request) {
        return new WelfareCheck(
                UUID.randomUUID(),
                request.careRecipientId(),
                request.reason(),
                WelfareCheckStatus.PENDING,
                request.assigneeId(),
                null);
    }
}
