package vn.homecare.review.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.review.dto.request.ComplaintSearchRequest;
import vn.homecare.review.dto.request.CreateComplaintRequest;
import vn.homecare.review.dto.request.RespondComplaintRequest;
import vn.homecare.review.dto.response.ComplaintResponse;
import vn.homecare.review.service.ComplaintService;

/** Customer/caregiver complaints and off-platform violation reports (API-SV13-003 → 005, US-12-004, 007). */
@RestController
@RequestMapping("/api/v1/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER')")
    public ComplaintResponse createComplaint(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateComplaintRequest request) {
        return complaintService.createComplaint(jwt, request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER', 'DISPATCHER', 'ADMIN')")
    public Page<ComplaintResponse> listComplaints(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            Pageable pageable) {
        return complaintService.listComplaints(jwt, new ComplaintSearchRequest(status, category), pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CAREGIVER', 'DISPATCHER', 'ADMIN')")
    public ComplaintResponse getComplaint(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return complaintService.getComplaint(jwt, id);
    }

    @PostMapping("/{id}/responses")
    @PreAuthorize("hasAnyRole('CAREGIVER', 'DISPATCHER')")
    public ComplaintResponse respondComplaint(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody RespondComplaintRequest request) {
        return complaintService.respondComplaint(jwt, id, request);
    }
}
