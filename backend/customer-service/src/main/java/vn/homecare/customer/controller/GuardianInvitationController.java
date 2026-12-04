package vn.homecare.customer.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.customer.dto.request.InviteGuardianRequest;
import vn.homecare.customer.dto.response.GuardianshipResponse;
import vn.homecare.customer.service.GuardianshipService;

/** Family guardianship co-management invitations and revocations (API-SV05-011, 012, US-02-006). */
@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('CUSTOMER')")
public class GuardianInvitationController {

    private final GuardianshipService guardianshipService;

    public GuardianInvitationController(GuardianshipService guardianshipService) {
        this.guardianshipService = guardianshipService;
    }

    @GetMapping("/care-recipients/{id}/guardian-invitations")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<GuardianshipResponse> listGuardians(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return guardianshipService.listGuardians(jwt, id);
    }

    @PostMapping("/care-recipients/{id}/guardian-invitations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public GuardianshipResponse inviteGuardian(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody InviteGuardianRequest request) {
        return guardianshipService.invite(jwt, id, request);
    }

    @PostMapping("/guardian-invitations/{token}/accept")
    @PreAuthorize("hasRole('CUSTOMER')")
    public GuardianshipResponse acceptInvitation(@AuthenticationPrincipal Jwt jwt, @PathVariable String token) {
        return guardianshipService.acceptInvitation(jwt, token);
    }

    @DeleteMapping("/care-recipients/{id}/guardian-invitations/{guardianshipId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('CUSTOMER')")
    public void revokeGuardian(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID guardianshipId) {
        guardianshipService.revoke(jwt, id, guardianshipId);
    }
}
