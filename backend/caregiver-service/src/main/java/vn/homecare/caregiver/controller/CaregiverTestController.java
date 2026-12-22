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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.request.CreateCaregiverTestRequest;
import vn.homecare.caregiver.dto.request.SubmitTestAttemptRequest;
import vn.homecare.caregiver.dto.response.CaregiverTestSessionResponse;
import vn.homecare.caregiver.dto.response.CaregiverTestSummaryResponse;
import vn.homecare.caregiver.dto.response.TestAttemptResponse;
import vn.homecare.caregiver.service.CaregiverTestService;

@RestController
@RequestMapping("/api/v1/caregivers")
public class CaregiverTestController {
    private final CaregiverTestService service;

    public CaregiverTestController(CaregiverTestService service) {
        this.service = service;
    }

    @PostMapping("/me/tests/{testCode}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public CaregiverTestSessionResponse start(@AuthenticationPrincipal Jwt jwt, @PathVariable String testCode) {
        return service.start(accountId(jwt), testCode);
    }

    @PostMapping("/me/tests/sessions/{sessionId}/submit")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public TestAttemptResponse submit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID sessionId,
            @Valid @RequestBody SubmitTestAttemptRequest request) {
        return service.submit(accountId(jwt), sessionId, request);
    }

    @PostMapping("/me/tests/{testCode}/attempts")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public TestAttemptResponse submitForTest(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String testCode,
            @RequestParam UUID sessionId,
            @Valid @RequestBody SubmitTestAttemptRequest request) {
        return service.submitForTest(accountId(jwt), testCode, sessionId, request);
    }

    @GetMapping("/tests")
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public List<CaregiverTestSummaryResponse> list() {
        return service.listActiveTests();
    }

    @PostMapping("/admin/tests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CaregiverTestSummaryResponse create(@Valid @RequestBody CreateCaregiverTestRequest request) {
        return service.createTest(request);
    }

    private static UUID accountId(Jwt jwt) {
        String id = jwt.getClaimAsString("accountId");
        return UUID.fromString(id == null ? jwt.getSubject() : id);
    }
}
