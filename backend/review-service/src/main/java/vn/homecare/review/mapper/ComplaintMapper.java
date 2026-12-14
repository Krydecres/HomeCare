package vn.homecare.review.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.review.dto.response.ComplaintResponse;
import vn.homecare.review.dto.response.DisputeResponse;
import vn.homecare.review.entity.Complaint;
import vn.homecare.review.entity.Dispute;

/** Complaint and Dispute mappers (NM-0286). */
@Mapper(componentModel = "spring")
public interface ComplaintMapper {

    @Mapping(target = "category", expression = "java(complaint.getCategory().name())")
    @Mapping(target = "status", expression = "java(complaint.getStatus().name())")
    ComplaintResponse toResponse(Complaint complaint);

    @Mapping(target = "decision", expression = "java(dispute.getDecision().name())")
    DisputeResponse toDisputeResponse(Dispute dispute);
}
