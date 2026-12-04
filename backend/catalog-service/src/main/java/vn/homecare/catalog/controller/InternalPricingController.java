package vn.homecare.catalog.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.catalog.dto.request.PriceQuoteRequest;
import vn.homecare.catalog.dto.response.HospitalResponse;
import vn.homecare.catalog.dto.response.PolicyVersionResponse;
import vn.homecare.catalog.dto.response.PriceQuoteResponse;
import vn.homecare.catalog.dto.response.ServiceAreaResponse;
import vn.homecare.catalog.dto.response.ServiceRequirementResponse;
import vn.homecare.catalog.service.CareServiceCatalogService;
import vn.homecare.catalog.service.HospitalService;
import vn.homecare.catalog.service.PolicyService;
import vn.homecare.catalog.service.PricingService;
import vn.homecare.catalog.service.ServiceAreaService;

/**
 * Internal endpoints for booking-service, dispatch-service, caregiver-service, payment-service, and customer-service
 * (API-SV07-017 → 019 + internal area/hospital lookups). Protected by {@code ROLE_SYSTEM}.
 */
@RestController
@RequestMapping("/internal/v1")
@PreAuthorize("hasRole('SYSTEM')")
public class InternalPricingController {

    private final PricingService pricingService;
    private final PolicyService policyService;
    private final CareServiceCatalogService careServiceCatalogService;
    private final ServiceAreaService serviceAreaService;
    private final HospitalService hospitalService;

    public InternalPricingController(
            PricingService pricingService,
            PolicyService policyService,
            CareServiceCatalogService careServiceCatalogService,
            ServiceAreaService serviceAreaService,
            HospitalService hospitalService) {
        this.pricingService = pricingService;
        this.policyService = policyService;
        this.careServiceCatalogService = careServiceCatalogService;
        this.serviceAreaService = serviceAreaService;
        this.hospitalService = hospitalService;
    }

    @PostMapping("/pricing/quotes")
    @PreAuthorize("hasRole('SYSTEM')")
    public PriceQuoteResponse quote(@Valid @RequestBody PriceQuoteRequest request) {
        return pricingService.quote(request);
    }

    @GetMapping("/policies/active")
    @PreAuthorize("hasRole('SYSTEM')")
    public PolicyVersionResponse getActivePolicy(@RequestParam(required = false) Integer version) {
        return policyService.getActiveOrByVersion(version);
    }

    @GetMapping("/services/{id}/requirements")
    @PreAuthorize("hasRole('SYSTEM')")
    public ServiceRequirementResponse getServiceRequirements(@PathVariable UUID id) {
        return careServiceCatalogService.getRequirements(id);
    }

    @GetMapping("/service-areas/{wardCode}")
    @PreAuthorize("hasRole('SYSTEM')")
    public ServiceAreaResponse getServiceArea(@PathVariable String wardCode) {
        return serviceAreaService.getByWardCode(wardCode);
    }

    @GetMapping("/hospitals/{id}")
    @PreAuthorize("hasRole('SYSTEM')")
    public HospitalResponse getHospital(@PathVariable UUID id) {
        return hospitalService.getHospital(id);
    }
}
