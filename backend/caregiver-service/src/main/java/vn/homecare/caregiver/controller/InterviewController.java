package vn.homecare.caregiver.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.request.BookInterviewRequest;
import vn.homecare.caregiver.dto.request.CreateInterviewSlotRequest;
import vn.homecare.caregiver.dto.request.RecordInterviewRubricRequest;
import vn.homecare.caregiver.dto.response.InterviewSlotResponse;
import vn.homecare.caregiver.service.InterviewService;

@RestController
@RequestMapping("/api/v1")
public class InterviewController {
    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @GetMapping("/caregivers/me/interview-slots")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public List<InterviewSlotResponse> openSlots() {
        return interviewService.openSlots();
    }

    @PostMapping("/caregivers/me/interviews")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public InterviewSlotResponse book(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BookInterviewRequest request) {
        return interviewService.book(accountId(jwt), request.slotId());
    }

    @GetMapping("/admin/interviews")
    @PreAuthorize("hasRole('ADMIN')")
    public List<InterviewSlotResponse> queue() {
        return interviewService.queue();
    }

    @PostMapping("/admin/interview-slots")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public InterviewSlotResponse createSlot(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateInterviewSlotRequest request) {
        return interviewService.createSlot(accountId(jwt), request);
    }

    @PostMapping("/admin/interviews/{interviewId}/rubric")
    @PreAuthorize("hasRole('ADMIN')")
    public InterviewSlotResponse record(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID interviewId,
            @Valid @RequestBody RecordInterviewRubricRequest request) {
        return interviewService.record(accountId(jwt), interviewId, request);
    }

    private static UUID accountId(Jwt jwt) {
        String id = jwt.getClaimAsString("accountId");
        return UUID.fromString(id == null ? jwt.getSubject() : id);
    }
}
