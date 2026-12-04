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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.customer.dto.request.SetCaregiverPreferenceRequest;
import vn.homecare.customer.dto.request.UpdateCustomerProfileRequest;
import vn.homecare.customer.dto.response.CaregiverPreferenceResponse;
import vn.homecare.customer.dto.response.CustomerProfileResponse;
import vn.homecare.customer.service.CaregiverPreferenceService;
import vn.homecare.customer.service.CustomerService;

/** Customer self-profile and favorite/blocked caregiver preferences (API-SV05-001, 002, 014). */
@RestController
@RequestMapping("/api/v1/customers/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerController {

    private final CustomerService customerService;
    private final CaregiverPreferenceService caregiverPreferenceService;

    public CustomerController(CustomerService customerService, CaregiverPreferenceService caregiverPreferenceService) {
        this.customerService = customerService;
        this.caregiverPreferenceService = caregiverPreferenceService;
    }

    @GetMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public CustomerProfileResponse getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        return customerService.getMyProfile(jwt);
    }

    @PutMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public CustomerProfileResponse updateMyProfile(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateCustomerProfileRequest request) {
        return customerService.updateMyProfile(jwt, request);
    }

    @GetMapping("/caregiver-preferences")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<CaregiverPreferenceResponse> listMyCaregiverPreferences(@AuthenticationPrincipal Jwt jwt) {
        return caregiverPreferenceService.listMyPreferences(jwt);
    }

    @PutMapping("/caregiver-preferences/{caregiverId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CaregiverPreferenceResponse setCaregiverPreference(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID caregiverId,
            @Valid @RequestBody SetCaregiverPreferenceRequest request) {
        return caregiverPreferenceService.setPreference(jwt, caregiverId, request);
    }

    @DeleteMapping("/caregiver-preferences/{caregiverId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('CUSTOMER')")
    public void deleteCaregiverPreference(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID caregiverId) {
        caregiverPreferenceService.removePreference(jwt, caregiverId);
    }
}
