package vn.homecare.catalog.controller;

import jakarta.validation.Valid;
import java.util.List;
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
import vn.homecare.catalog.dto.request.RegisterAreaInterestRequest;
import vn.homecare.catalog.dto.request.UpsertServiceAreaRequest;
import vn.homecare.catalog.dto.response.AreaInterestResponse;
import vn.homecare.catalog.dto.response.ServiceAreaResponse;
import vn.homecare.catalog.service.ServiceAreaService;

/** Service area browsing, waitlist registration, and admin status/emergency suspension (API-SV07-009, 010). */
@RestController
@RequestMapping("/api/v1")
public class ServiceAreaController {

    private final ServiceAreaService serviceAreaService;

    public ServiceAreaController(ServiceAreaService serviceAreaService) {
        this.serviceAreaService = serviceAreaService;
    }

    @GetMapping("/service-areas")
    @PreAuthorize("permitAll()")
    public List<ServiceAreaResponse> listServiceAreas() {
        return serviceAreaService.listAreas();
    }

    @PostMapping("/service-areas/{wardCode}/interest")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public AreaInterestResponse registerInterest(
            @PathVariable String wardCode,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody(required = false) RegisterAreaInterestRequest request) {
        return serviceAreaService.registerInterest(wardCode, jwt, request);
    }

    @PutMapping("/admin/service-areas/{wardCode}")
    @PreAuthorize("hasRole('ADMIN')")
    public ServiceAreaResponse upsertServiceArea(
            @PathVariable String wardCode, @Valid @RequestBody UpsertServiceAreaRequest request) {
        return serviceAreaService.upsertArea(wardCode, request);
    }
}
