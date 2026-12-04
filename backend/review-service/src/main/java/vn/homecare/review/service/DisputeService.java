package vn.homecare.review.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.review.dto.request.AppealDisputeRequest;
import vn.homecare.review.dto.request.ResolveDisputeRequest;
import vn.homecare.review.dto.response.DisputeResponse;

public interface DisputeService {
    DisputeResponse getByComplaintOrId(UUID id);

    DisputeResponse resolve(Jwt jwt, UUID complaintOrDisputeId, ResolveDisputeRequest request);

    DisputeResponse appeal(Jwt jwt, UUID disputeId, AppealDisputeRequest request);
}
