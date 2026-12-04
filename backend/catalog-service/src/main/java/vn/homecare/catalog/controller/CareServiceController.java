package vn.homecare.catalog.controller;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.catalog.dto.request.ServiceSearchRequest;
import vn.homecare.catalog.dto.response.CareServiceDetailResponse;
import vn.homecare.catalog.dto.response.CareServiceSummaryResponse;
import vn.homecare.catalog.dto.response.ServicePackageResponse;
import vn.homecare.catalog.service.CareServiceCatalogService;
import vn.homecare.catalog.service.PackageService;

/** Public/authenticated catalog browsing endpoints (API-SV07-001, 002, 007). */
@RestController
@RequestMapping("/api/v1")
public class CareServiceController {

    private final CareServiceCatalogService careServiceCatalogService;
    private final PackageService packageService;

    public CareServiceController(CareServiceCatalogService careServiceCatalogService, PackageService packageService) {
        this.careServiceCatalogService = careServiceCatalogService;
        this.packageService = packageService;
    }

    @GetMapping("/services")
    @PreAuthorize("permitAll()")
    public List<CareServiceSummaryResponse> listServices(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String wardCode,
            @RequestParam(required = false) Boolean requiresMedical) {
        return careServiceCatalogService.listVisible(new ServiceSearchRequest(category, wardCode, requiresMedical));
    }

    @GetMapping("/services/{id}")
    @PreAuthorize("permitAll()")
    public CareServiceDetailResponse getServiceDetail(@PathVariable UUID id) {
        return careServiceCatalogService.getDetail(id, false);
    }

    @GetMapping("/packages")
    @PreAuthorize("isAuthenticated()")
    public List<ServicePackageResponse> listPackages(@RequestParam(required = false) UUID careServiceId) {
        return packageService.listPackages(careServiceId, false);
    }
}
