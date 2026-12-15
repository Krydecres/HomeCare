package vn.homecare.catalog.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.catalog.dto.request.UpsertPromotionRequest;
import vn.homecare.catalog.dto.request.ValidatePromotionRequest;
import vn.homecare.catalog.dto.response.PromotionResponse;
import vn.homecare.catalog.dto.response.PromotionValidationResponse;
import vn.homecare.catalog.entity.DiscountType;
import vn.homecare.catalog.entity.Promotion;
import vn.homecare.catalog.mapper.PolicyMapper;
import vn.homecare.catalog.repository.PromotionRepository;
import vn.homecare.catalog.repository.PromotionUsageRepository;
import vn.homecare.catalog.security.CatalogActorResolver;
import vn.homecare.catalog.service.PromotionService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

@Service
public class PromotionServiceImpl implements PromotionService {

    private final PromotionRepository promotionRepository;
    private final PromotionUsageRepository promotionUsageRepository;
    private final PolicyMapper policyMapper;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public PromotionServiceImpl(
            PromotionRepository promotionRepository,
            PromotionUsageRepository promotionUsageRepository,
            PolicyMapper policyMapper,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.promotionRepository = promotionRepository;
        this.promotionUsageRepository = promotionUsageRepository;
        this.policyMapper = policyMapper;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PromotionResponse> listPromotions() {
        return promotionRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(policyMapper::toPromotionResponse)
                .toList();
    }

    @Override
    @Transactional
    public PromotionResponse upsert(UpsertPromotionRequest request) {
        if (!request.validTo().isAfter(request.validFrom())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Hạn sử dụng mã khuyến mãi phải sau ngày bắt đầu.");
        }
        String normalizedCode = request.code().trim().toUpperCase();
        Promotion promo;
        if (request.id() != null) {
            promo = promotionRepository
                    .findById(request.id())
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.NOT_FOUND, "PROMOTION_INVALID", "Không tìm thấy mã khuyến mãi."));
            promotionRepository
                    .findByCodeIgnoreCase(normalizedCode)
                    .filter(other -> !other.getId().equals(request.id()))
                    .ifPresent(other -> {
                        throw new BusinessException(
                                HttpStatus.CONFLICT, "PROMOTION_CODE_EXISTS", "Mã khuyến mãi đã tồn tại.");
                    });
        } else {
            if (promotionRepository.existsByCodeIgnoreCase(normalizedCode)) {
                throw new BusinessException(HttpStatus.CONFLICT, "PROMOTION_CODE_EXISTS", "Mã khuyến mãi đã tồn tại.");
            }
            promo = new Promotion();
        }

        promo.setCode(normalizedCode);
        promo.setName(request.name().trim());
        promo.setDiscountType(DiscountType.valueOf(request.discountType()));
        promo.setDiscountValue(request.discountValue());
        promo.setMaxDiscountVnd(request.maxDiscountVnd());
        promo.setMinOrderVnd(request.minOrderVnd());
        promo.setMaxUses(request.maxUses());
        promo.setOnePerAccount(request.onePerAccount());
        promo.setCompensationVoucher(request.compensationVoucher());
        promo.setTargetAccountId(request.targetAccountId());
        promo.setValidFrom(request.validFrom());
        promo.setValidTo(request.validTo());
        promo.setActive(request.active());

        Promotion saved = promotionRepository.save(promo);
        auditEventRecorder.record("PROMOTION_UPSERTED", "Promotion", saved.getId(), saved.getCode());
        return policyMapper.toPromotionResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PromotionValidationResponse validate(Jwt jwt, ValidatePromotionRequest request) {
        UUID accountId = CatalogActorResolver.accountId(jwt);
        long discount = computeValidDiscount(request.code(), accountId, request.orderAmountVnd());
        return new PromotionValidationResponse(
                request.code().trim().toUpperCase(),
                true,
                discount,
                Math.max(0L, request.orderAmountVnd() - discount),
                true,
                "Áp dụng mã khuyến mãi thành công (nền tảng tài trợ 100% khoản giảm).");
    }

    @Override
    @Transactional(readOnly = true)
    public long computeValidDiscount(String code, UUID accountId, long orderAmountVnd) {
        Promotion promo = promotionRepository
                .findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "PROMOTION_INVALID", "Mã khuyến mãi không tồn tại."));

        Instant now = Instant.now(clock);
        if (!promo.isActive() || now.isBefore(promo.getValidFrom()) || now.isAfter(promo.getValidTo())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "PROMOTION_EXPIRED", "Mã khuyến mãi đã hết hạn hoặc tạm ngưng.");
        }
        if (promo.getUsedCount() >= promo.getMaxUses()) {
            throw new BusinessException(HttpStatus.CONFLICT, "PROMOTION_EXPIRED", "Mã khuyến mãi đã hết lượt sử dụng.");
        }
        if (promo.getTargetAccountId() != null && !promo.getTargetAccountId().equals(accountId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "PROMOTION_INVALID", "Voucher bồi thường này thuộc tài khoản khác.");
        }
        if (promo.isOnePerAccount()
                && accountId != null
                && promotionUsageRepository.existsByPromotionIdAndAccountId(promo.getId(), accountId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "PROMOTION_INVALID", "Bạn đã sử dụng mã khuyến mãi này trước đó.");
        }
        if (orderAmountVnd < promo.getMinOrderVnd()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "PROMOTION_INVALID", "Giá trị đơn chưa đạt mức tối thiểu để áp dụng mã.");
        }

        long rawDiscount = promo.getDiscountType() == DiscountType.PERCENT
                ? (orderAmountVnd * promo.getDiscountValue()) / 100L
                : promo.getDiscountValue();
        if (promo.getMaxDiscountVnd() != null) {
            rawDiscount = Math.min(rawDiscount, promo.getMaxDiscountVnd());
        }
        return Math.min(rawDiscount, orderAmountVnd);
    }
}
