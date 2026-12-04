package vn.homecare.review.service;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.review.dto.request.ComplaintSearchRequest;
import vn.homecare.review.dto.request.CreateComplaintRequest;
import vn.homecare.review.dto.request.RespondComplaintRequest;
import vn.homecare.review.dto.response.ComplaintResponse;

public interface ComplaintService {
    ComplaintResponse createComplaint(Jwt jwt, CreateComplaintRequest request);

    Page<ComplaintResponse> listComplaints(Jwt jwt, ComplaintSearchRequest filter, Pageable pageable);

    ComplaintResponse getComplaint(Jwt jwt, UUID id);

    ComplaintResponse respondComplaint(Jwt jwt, UUID id, RespondComplaintRequest request);
}
