package vn.homecare.catalog.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.catalog.dto.request.CreatePolicyVersionRequest;
import vn.homecare.catalog.dto.request.UpsertPromotionRequest;
import vn.homecare.catalog.dto.response.PolicyVersionResponse;
import vn.homecare.catalog.dto.response.PromotionResponse;
import vn.homecare.catalog.service.PolicyService;
import vn.homecare.catalog.service.PromotionService;

/** Admin policy versions, operational parameters, and promotions (API-SV07-013, 014, 015). */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminPolicyController {

    private final PolicyService policyService;
    private final PromotionService promotionService;

    public AdminPolicyController(PolicyService policyService, PromotionService promotionService) {
        this.policyService = policyService;
        this.promotionService = promotionService;
    }

    @GetMapping("/policies")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACCOUNTANT')")
    public List<PolicyVersionResponse> listPolicies() {
        return policyService.listPolicies();
    }

    @PostMapping("/policies")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public PolicyVersionResponse createPolicyVersion(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreatePolicyVersionRequest request) {
        return policyService.createVersion(jwt, request);
    }

    @GetMapping("/promotions")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PromotionResponse> listPromotions() {
        return promotionService.listPromotions();
    }

    @PostMapping("/promotions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public PromotionResponse upsertPromotion(@Valid @RequestBody UpsertPromotionRequest request) {
        return promotionService.upsert(request);
    }
}
