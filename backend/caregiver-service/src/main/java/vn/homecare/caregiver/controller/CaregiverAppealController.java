package vn.homecare.caregiver.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.request.DecideCaregiverAppealRequest;
import vn.homecare.caregiver.dto.request.SubmitCaregiverAppealRequest;
import vn.homecare.caregiver.dto.response.CaregiverAppealResponse;
import vn.homecare.caregiver.service.CaregiverAppealService;

@RestController
@RequestMapping("/api/v1")
public class CaregiverAppealController {
    private final CaregiverAppealService appealService;

    public CaregiverAppealController(CaregiverAppealService appealService) {
        this.appealService = appealService;
    }

    @PostMapping("/caregivers/me/appeals")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CAREGIVER_PENDING','CAREGIVER')")
    public CaregiverAppealResponse submit(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SubmitCaregiverAppealRequest request) {
        return appealService.submit(accountId(jwt), request);
    }

    @PostMapping("/admin/caregivers/appeals/{appealId}/decision")
    @PreAuthorize("hasRole('ADMIN')")
    public CaregiverAppealResponse decide(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID appealId,
            @Valid @RequestBody DecideCaregiverAppealRequest request) {
        return appealService.decide(appealId, accountId(jwt), request);
    }

    private static UUID accountId(Jwt jwt) {
        String id = jwt.getClaimAsString("accountId");
        return UUID.fromString(id == null ? jwt.getSubject() : id);
    }
}
