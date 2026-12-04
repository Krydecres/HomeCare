package vn.homecare.catalog.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.catalog.dto.request.ValidatePromotionRequest;
import vn.homecare.catalog.dto.response.PromotionValidationResponse;
import vn.homecare.catalog.service.PromotionService;

/** Customer promotion validation endpoint (API-SV07-016, US-04-007). */
@RestController
@RequestMapping("/api/v1/promotions")
public class PromotionController {

    private final PromotionService promotionService;

    public PromotionController(PromotionService promotionService) {
        this.promotionService = promotionService;
    }

    @PostMapping("/validate")
    @PreAuthorize("hasRole('CUSTOMER')")
    public PromotionValidationResponse validatePromotion(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ValidatePromotionRequest request) {
        return promotionService.validate(jwt, request);
    }
}
