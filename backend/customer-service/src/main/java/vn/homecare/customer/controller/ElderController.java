package vn.homecare.customer.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.customer.dto.response.ElderHomeResponse;
import vn.homecare.customer.service.CareRecipientService;

/** Simplified single-page endpoint for Elder Mode (API-SV05-016, WF-C-18, US-02-008). */
@RestController
@RequestMapping("/api/v1/elder")
@PreAuthorize("hasRole('ELDER')")
public class ElderController {

    private final CareRecipientService careRecipientService;

    public ElderController(CareRecipientService careRecipientService) {
        this.careRecipientService = careRecipientService;
    }

    @GetMapping("/home")
    @PreAuthorize("hasRole('ELDER')")
    public ElderHomeResponse getElderHome(@AuthenticationPrincipal Jwt jwt) {
        return careRecipientService.getElderHome(jwt);
    }
}
