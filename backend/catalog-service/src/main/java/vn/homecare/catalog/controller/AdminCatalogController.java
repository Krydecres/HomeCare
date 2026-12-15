package vn.homecare.catalog.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.catalog.dto.request.UpdateServicePricesRequest;
import vn.homecare.catalog.dto.request.UpdateSurchargesRequest;
import vn.homecare.catalog.dto.request.UpsertCareServiceRequest;
import vn.homecare.catalog.dto.request.UpsertServicePackageRequest;
import vn.homecare.catalog.dto.response.CareServiceDetailResponse;
import vn.homecare.catalog.dto.response.CareServiceSummaryResponse;
import vn.homecare.catalog.dto.response.ServicePackageResponse;
import vn.homecare.catalog.dto.response.ServicePriceResponse;
import vn.homecare.catalog.dto.response.SurchargeResponse;
import vn.homecare.catalog.service.CareServiceCatalogService;
import vn.homecare.catalog.service.PackageService;
import vn.homecare.catalog.service.PricingService;

/** Admin catalog, pricing, surcharge, and package endpoints (API-SV07-003 → 006, 008). */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCatalogController {

    private final CareServiceCatalogService careServiceCatalogService;
    private final PricingService pricingService;
    private final PackageService packageService;

    public AdminCatalogController(
            CareServiceCatalogService careServiceCatalogService,
            PricingService pricingService,
            PackageService packageService) {
        this.careServiceCatalogService = careServiceCatalogService;
        this.pricingService = pricingService;
        this.packageService = packageService;
    }

    @GetMapping("/services")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CareServiceSummaryResponse> listAllServices() {
        return careServiceCatalogService.listAllForAdmin();
    }

    @GetMapping("/services/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CareServiceDetailResponse getServiceForAdmin(@PathVariable UUID id) {
        return careServiceCatalogService.getDetail(id, true);
    }

    @PostMapping("/services")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CareServiceDetailResponse createService(@Valid @RequestBody UpsertCareServiceRequest request) {
        return careServiceCatalogService.create(request);
    }

    @PutMapping("/services/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CareServiceDetailResponse updateService(
            @PathVariable UUID id, @Valid @RequestBody UpsertCareServiceRequest request) {
        return careServiceCatalogService.update(id, request);
    }

    @PutMapping("/services/{id}/prices")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ServicePriceResponse> updatePrices(
            @PathVariable UUID id, @Valid @RequestBody UpdateServicePricesRequest request) {
        return pricingService.updateServicePrices(id, request);
    }

    @GetMapping("/surcharges")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SurchargeResponse> listSurcharges() {
        return pricingService.listSurcharges(false);
    }

    @PutMapping("/surcharges")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SurchargeResponse> updateSurcharges(@Valid @RequestBody UpdateSurchargesRequest request) {
        return pricingService.updateSurcharges(request);
    }

    @GetMapping("/packages")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ServicePackageResponse> listAllPackages() {
        return packageService.listPackages(null, true);
    }

    @PostMapping("/packages")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ServicePackageResponse upsertPackage(@Valid @RequestBody UpsertServicePackageRequest request) {
        return packageService.upsert(request);
    }
}
