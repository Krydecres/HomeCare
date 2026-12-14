package vn.homecare.notification.controller;

import jakarta.validation.constraints.Pattern;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.notification.dto.response.EmergencyLinkResponse;
import vn.homecare.notification.service.EmergencyLinkService;

/**
 * API-SV12-016 (US-11-006): page behind the SMS link for emergency contacts without an account. "Khách vãng lai" by
 * design – the 192-bit one-time token is the credential, valid 24 h, usable once, rate-limited at the gateway.
 */
@RestController
@Validated
@RequestMapping("/api/v1/emergency-links")
@PreAuthorize("permitAll()")
public class EmergencyLinkController {

    private final EmergencyLinkService emergencyLinkService;

    public EmergencyLinkController(EmergencyLinkService emergencyLinkService) {
        this.emergencyLinkService = emergencyLinkService;
    }

    @GetMapping("/{token}")
    @PreAuthorize("permitAll()")
    public EmergencyLinkResponse openEmergencyLink(
            @PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{20,64}") String token) {
        return emergencyLinkService.open(token);
    }
}
