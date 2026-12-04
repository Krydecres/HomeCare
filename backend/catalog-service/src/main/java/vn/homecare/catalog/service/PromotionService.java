package vn.homecare.catalog.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.catalog.dto.request.UpsertPromotionRequest;
import vn.homecare.catalog.dto.request.ValidatePromotionRequest;
import vn.homecare.catalog.dto.response.PromotionResponse;
import vn.homecare.catalog.dto.response.PromotionValidationResponse;

public interface PromotionService {
    List<PromotionResponse> listPromotions();

    PromotionResponse upsert(UpsertPromotionRequest request);

    PromotionValidationResponse validate(Jwt jwt, ValidatePromotionRequest request);

    long computeValidDiscount(String code, UUID accountId, long orderAmountVnd);
}
