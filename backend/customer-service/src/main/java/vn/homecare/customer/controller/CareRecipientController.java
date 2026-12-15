package vn.homecare.customer.controller;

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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.customer.dto.request.CreateCareAddressRequest;
import vn.homecare.customer.dto.request.CreateCareRecipientRequest;
import vn.homecare.customer.dto.request.RecordRecipientConsentRequest;
import vn.homecare.customer.dto.request.ReplaceEmergencyContactsRequest;
import vn.homecare.customer.dto.request.UpdateCareAddressRequest;
import vn.homecare.customer.dto.request.UpdateCareRecipientRequest;
import vn.homecare.customer.dto.request.UpdateHealthProfileRequest;
import vn.homecare.customer.dto.request.UpdateMatchingPreferencesRequest;
import vn.homecare.customer.dto.response.CareAddressResponse;
import vn.homecare.customer.dto.response.CareRecipientResponse;
import vn.homecare.customer.dto.response.CareRecipientSummaryResponse;
import vn.homecare.customer.dto.response.EmergencyContactResponse;
import vn.homecare.customer.dto.response.HealthProfileResponse;
import vn.homecare.customer.dto.response.MatchingPreferencesResponse;
import vn.homecare.customer.dto.response.RecipientConsentResponse;
import vn.homecare.customer.service.CareAddressService;
import vn.homecare.customer.service.CareRecipientService;
import vn.homecare.customer.service.EmergencyContactService;
import vn.homecare.customer.service.HealthProfileService;
import vn.homecare.customer.service.RecipientConsentService;

/** Care recipient profiles, baseline health, addresses, emergency contacts, consents, and matching preferences. */
@RestController
@RequestMapping("/api/v1/care-recipients")
public class CareRecipientController {

    private static final String DETAIL_ROLES = "hasAnyRole('CUSTOMER', 'ELDER', 'CAREGIVER', 'DISPATCHER', 'ADMIN')";

    private final CareRecipientService careRecipientService;
    private final HealthProfileService healthProfileService;
    private final CareAddressService careAddressService;
    private final EmergencyContactService emergencyContactService;
    private final RecipientConsentService recipientConsentService;

    public CareRecipientController(
            CareRecipientService careRecipientService,
            HealthProfileService healthProfileService,
            CareAddressService careAddressService,
            EmergencyContactService emergencyContactService,
            RecipientConsentService recipientConsentService) {
        this.careRecipientService = careRecipientService;
        this.healthProfileService = healthProfileService;
        this.careAddressService = careAddressService;
        this.emergencyContactService = emergencyContactService;
        this.recipientConsentService = recipientConsentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ELDER')")
    public List<CareRecipientSummaryResponse> listMyCareRecipients(@AuthenticationPrincipal Jwt jwt) {
        return careRecipientService.listMyRecipients(jwt);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public CareRecipientResponse createCareRecipient(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateCareRecipientRequest request) {
        return careRecipientService.create(jwt, request);
    }

    @GetMapping("/{id}")
    @PreAuthorize(DETAIL_ROLES)
    public CareRecipientResponse getCareRecipientDetail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return careRecipientService.getDetail(jwt, id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CareRecipientResponse updateCareRecipient(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCareRecipientRequest request) {
        return careRecipientService.update(jwt, id, request);
    }

    @GetMapping("/{id}/health-profile")
    @PreAuthorize(DETAIL_ROLES)
    public HealthProfileResponse getHealthProfile(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return healthProfileService.getProfile(jwt, id);
    }

    @PutMapping("/{id}/health-profile")
    @PreAuthorize("hasRole('CUSTOMER')")
    public HealthProfileResponse updateHealthProfile(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateHealthProfileRequest request) {
        return healthProfileService.updateProfile(jwt, id, request);
    }

    @GetMapping("/{id}/addresses")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<CareAddressResponse> listAddresses(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return careAddressService.listAddresses(jwt, id);
    }

    @PostMapping("/{id}/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public CareAddressResponse createAddress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody CreateCareAddressRequest request) {
        return careAddressService.createAddress(jwt, id, request);
    }

    @PutMapping("/{id}/addresses/{addressId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CareAddressResponse updateAddress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @PathVariable UUID addressId,
            @Valid @RequestBody UpdateCareAddressRequest request) {
        return careAddressService.updateAddress(jwt, id, addressId, request);
    }

    @GetMapping("/{id}/emergency-contacts")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<EmergencyContactResponse> listEmergencyContacts(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return emergencyContactService.listContacts(jwt, id);
    }

    @PutMapping("/{id}/emergency-contacts")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<EmergencyContactResponse> replaceEmergencyContacts(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ReplaceEmergencyContactsRequest request) {
        return emergencyContactService.replaceContacts(jwt, id, request);
    }

    @GetMapping("/{id}/consents")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<RecipientConsentResponse> listConsents(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return recipientConsentService.listConsents(jwt, id);
    }

    @PostMapping("/{id}/consents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public RecipientConsentResponse recordConsent(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody RecordRecipientConsentRequest request) {
        return recipientConsentService.recordConsent(jwt, id, request);
    }

    @GetMapping("/{id}/matching-preferences")
    @PreAuthorize("hasRole('CUSTOMER')")
    public MatchingPreferencesResponse getMatchingPreferences(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return careRecipientService.getMatchingPreferences(jwt, id);
    }

    @PutMapping("/{id}/matching-preferences")
    @PreAuthorize("hasRole('CUSTOMER')")
    public MatchingPreferencesResponse updateMatchingPreferences(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateMatchingPreferencesRequest request) {
        return careRecipientService.updateMatchingPreferences(jwt, id, request);
    }
}
