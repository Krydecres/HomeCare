package vn.homecare.carerecord.mapper;

import org.springframework.stereotype.Component;
import vn.homecare.carerecord.dto.request.CheckOutRequest;
import vn.homecare.carerecord.dto.response.VisitReportResponse;
import vn.homecare.carerecord.entity.VisitReport;

/** Manual mapper for VisitReport. */
@Component
public class VisitReportMapperImpl implements VisitReportMapper {

    @Override
    public VisitReportResponse toResponse(VisitReport entity) {
        return new VisitReportResponse(
                entity.getId(),
                entity.getVisit().getId(),
                entity.getSummaryEnc(),
                entity.getSentAt(),
                entity.getCreatedAt());
    }

    @Override
    public VisitReport toEntity(CheckOutRequest request) {
        return new VisitReport(null, null, request.summary(), null);
    }
}
