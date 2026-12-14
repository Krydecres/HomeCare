package vn.homecare.catalog.service.impl;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.catalog.dto.request.PriceQuoteRequest;
import vn.homecare.catalog.dto.request.UpdateServicePricesRequest;
import vn.homecare.catalog.dto.request.UpdateSurchargesRequest;
import vn.homecare.catalog.dto.response.PolicyVersionResponse;
import vn.homecare.catalog.dto.response.PriceQuoteResponse;
import vn.homecare.catalog.dto.response.PriceQuoteResponse.AppliedSurchargeLine;
import vn.homecare.catalog.dto.response.ServicePriceResponse;
import vn.homecare.catalog.dto.response.SurchargeResponse;
import vn.homecare.catalog.entity.CareService;
import vn.homecare.catalog.entity.PriceUnit;
import vn.homecare.catalog.entity.ServicePrice;
import vn.homecare.catalog.entity.Surcharge;
import vn.homecare.catalog.entity.SurchargeType;
import vn.homecare.catalog.event.CatalogPriceChangedEvent;
import vn.homecare.catalog.mapper.PricingMapper;
import vn.homecare.catalog.repository.CareServiceRepository;
import vn.homecare.catalog.repository.ServicePriceRepository;
import vn.homecare.catalog.repository.SurchargeRepository;
import vn.homecare.catalog.service.PolicyService;
import vn.homecare.catalog.service.PricingService;
import vn.homecare.catalog.service.PromotionService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@Service
public class PricingServiceImpl implements PricingService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String EVENT_PRICE_CHANGED = "catalog.price-changed";

    private final CareServiceRepository careServiceRepository;
    private final ServicePriceRepository servicePriceRepository;
    private final SurchargeRepository surchargeRepository;
    private final PolicyService policyService;
    private final PromotionService promotionService;
    private final PricingMapper pricingMapper;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public PricingServiceImpl(
            CareServiceRepository careServiceRepository,
            ServicePriceRepository servicePriceRepository,
            SurchargeRepository surchargeRepository,
            PolicyService policyService,
            PromotionService promotionService,
            PricingMapper pricingMapper,
            OutboxEventRecorder outboxEventRecorder,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.careServiceRepository = careServiceRepository;
        this.servicePriceRepository = servicePriceRepository;
        this.surchargeRepository = surchargeRepository;
        this.policyService = policyService;
        this.promotionService = promotionService;
        this.pricingMapper = pricingMapper;
        this.outboxEventRecorder = outboxEventRecorder;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public List<ServicePriceResponse> updateServicePrices(UUID careServiceId, UpdateServicePricesRequest request) {
        CareService service = careServiceRepository
                .findById(careServiceId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ chăm sóc."));

        validateNoPriceOverlap(request.prices());
        servicePriceRepository.deleteByCareServiceId(careServiceId);
        servicePriceRepository.flush();

        List<ServicePrice> entities = new ArrayList<>();
        for (UpdateServicePricesRequest.ServicePriceItem item : request.prices()) {
            ServicePrice price = new ServicePrice();
            price.setCareServiceId(careServiceId);
            price.setPriceUnit(PriceUnit.valueOf(item.priceUnit()));
            price.setCaregiverLevel(item.caregiverLevel());
            price.setWardCode(
                    item.wardCode() == null || item.wardCode().isBlank()
                            ? null
                            : item.wardCode().trim());
            price.setPriceVnd(item.priceVnd());
            price.setEffectiveFrom(item.effectiveFrom());
            price.setEffectiveTo(item.effectiveTo());
            entities.add(price);
        }
        List<ServicePrice> saved = servicePriceRepository.saveAll(entities);
        Instant now = Instant.now(clock);
        outboxEventRecorder.record(
                "CareService",
                service.getId(),
                EVENT_PRICE_CHANGED,
                new CatalogPriceChangedEvent(service.getId(), "SERVICE_PRICES_UPDATED", now));
        auditEventRecorder.record("SERVICE_PRICES_UPDATED", "CareService", service.getId(), service.getCode());
        return saved.stream().map(pricingMapper::toPriceResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SurchargeResponse> listSurcharges(boolean activeOnly) {
        List<Surcharge> list = activeOnly
                ? surchargeRepository.findByActiveTrueOrderBySurchargeTypeAsc()
                : surchargeRepository.findAllByOrderBySurchargeTypeAsc();
        return list.stream().map(pricingMapper::toSurchargeResponse).toList();
    }

    @Override
    @Transactional
    public List<SurchargeResponse> updateSurcharges(UpdateSurchargesRequest request) {
        List<Surcharge> result = new ArrayList<>();
        for (UpdateSurchargesRequest.SurchargeItem item : request.surcharges()) {
            SurchargeType type = SurchargeType.valueOf(item.surchargeType());
            Surcharge surcharge = surchargeRepository.findBySurchargeType(type).orElseGet(Surcharge::new);
            surcharge.setSurchargeType(type);
            surcharge.setRateBps(item.rateBps());
            surcharge.setFlatAmountVnd(item.flatAmountVnd());
            surcharge.setRule(item.rule() == null ? Map.of() : item.rule());
            surcharge.setActive(item.active());
            result.add(surchargeRepository.save(surcharge));
        }
        UUID auditTarget = result.getFirst().getId();
        outboxEventRecorder.record(
                "Surcharge",
                auditTarget,
                EVENT_PRICE_CHANGED,
                new CatalogPriceChangedEvent(null, "SURCHARGES_UPDATED", Instant.now(clock)));
        auditEventRecorder.record("SURCHARGES_UPDATED", "Surcharge", auditTarget, "Updated surcharge schedule");
        return result.stream().map(pricingMapper::toSurchargeResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PriceQuoteResponse quote(PriceQuoteRequest request) {
        CareService service = careServiceRepository
                .findById(request.careServiceId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ chăm sóc."));

        PriceUnit unit = PriceUnit.valueOf(request.priceUnit());
        String requestedLevel =
                request.caregiverLevel() == null || request.caregiverLevel().isBlank()
                        ? service.getMinLevel()
                        : request.caregiverLevel().trim();
        ZonedDateTime startVn = request.startTime().atZone(VN_ZONE);
        LocalDate shiftDate = startVn.toLocalDate();

        ServicePrice matchedPrice =
                servicePriceRepository
                        .findByCareServiceIdOrderByPriceUnitAscEffectiveFromDesc(request.careServiceId())
                        .stream()
                        .filter(p -> p.getPriceUnit() == unit)
                        .filter(p -> !p.getEffectiveFrom().isAfter(shiftDate)
                                && (p.getEffectiveTo() == null
                                        || !p.getEffectiveTo().isBefore(shiftDate)))
                        .filter(p -> p.getWardCode() == null || p.getWardCode().equalsIgnoreCase(request.wardCode()))
                        .sorted(Comparator.comparing((ServicePrice p) ->
                                        !p.getCaregiverLevel().equalsIgnoreCase(requestedLevel))
                                .thenComparing(p -> p.getWardCode() == null))
                        .findFirst()
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.UNPROCESSABLE_ENTITY,
                                "PRICE_NOT_CONFIGURED",
                                "Chưa cấu hình bảng giá cho dịch vụ và đơn vị thời gian đã chọn."));

        int staffCount = Math.max(request.staffCount(), service.getRequiredStaffCount());
        long unitPriceVnd = matchedPrice.getPriceVnd();
        long baseAmountVnd = unitPriceVnd * request.quantity() * staffCount;

        List<Surcharge> activeSurcharges = surchargeRepository.findByActiveTrueOrderBySurchargeTypeAsc();
        List<AppliedSurchargeLine> applied = new ArrayList<>();
        long rawSurchargeTotal = 0L;

        for (Surcharge surcharge : activeSurcharges) {
            if (applies(surcharge, startVn, Instant.now(clock), staffCount)) {
                long amount = (baseAmountVnd * surcharge.getRateBps()) / 10_000L + surcharge.getFlatAmountVnd();
                if (amount > 0) {
                    applied.add(new AppliedSurchargeLine(
                            surcharge.getSurchargeType().name(), surcharge.getRateBps(), amount));
                    rawSurchargeTotal += amount;
                }
            }
        }
        // US-04-003 Business Rule: cumulative surcharges capped at +100% of base amount.
        long surchargeAmountVnd = Math.min(rawSurchargeTotal, baseAmountVnd);

        PolicyVersionResponse policy = policyService.getActiveOrByVersion(null);
        long platformFeeVnd = policy.platformFeeVnd();
        long subtotal = baseAmountVnd + surchargeAmountVnd + platformFeeVnd;

        long discountAmountVnd = 0L;
        if (request.promotionCode() != null && !request.promotionCode().isBlank()) {
            discountAmountVnd = promotionService.computeValidDiscount(
                    request.promotionCode().trim(), request.accountId(), baseAmountVnd + surchargeAmountVnd);
        }

        long totalAmountVnd = Math.max(0L, subtotal - discountAmountVnd);
        return new PriceQuoteResponse(
                request.careServiceId(),
                unit.name(),
                request.quantity(),
                staffCount,
                unitPriceVnd,
                baseAmountVnd,
                surchargeAmountVnd,
                applied,
                discountAmountVnd,
                platformFeeVnd,
                totalAmountVnd,
                policy.policyVersion());
    }

    private static void validateNoPriceOverlap(List<UpdateServicePricesRequest.ServicePriceItem> items) {
        for (int i = 0; i < items.size(); i++) {
            var a = items.get(i);
            if (a.effectiveTo() != null && a.effectiveTo().isBefore(a.effectiveFrom())) {
                throw new BusinessException(
                        HttpStatus.CONFLICT, "PRICE_OVERLAP", "Ngày kết thúc hiệu lực không được trước ngày bắt đầu.");
            }
            for (int j = i + 1; j < items.size(); j++) {
                var b = items.get(j);
                boolean sameKey = a.priceUnit().equals(b.priceUnit())
                        && a.caregiverLevel().equals(b.caregiverLevel())
                        && Objects.equals(normalizeWard(a.wardCode()), normalizeWard(b.wardCode()));
                if (sameKey && rangesOverlap(a.effectiveFrom(), a.effectiveTo(), b.effectiveFrom(), b.effectiveTo())) {
                    throw new BusinessException(
                            HttpStatus.CONFLICT,
                            "PRICE_OVERLAP",
                            "Khoảng thời gian hiệu lực giá bị chồng lấn cho cùng đơn vị và cấp độ.");
                }
            }
        }
    }

    private static String normalizeWard(String ward) {
        return ward == null || ward.isBlank() ? null : ward.trim().toUpperCase();
    }

    private static boolean rangesOverlap(LocalDate s1, LocalDate e1, LocalDate s2, LocalDate e2) {
        LocalDate end1 = e1 == null ? LocalDate.MAX : e1;
        LocalDate end2 = e2 == null ? LocalDate.MAX : e2;
        return !s1.isAfter(end2) && !s2.isAfter(end1);
    }

    private static boolean applies(Surcharge surcharge, ZonedDateTime startVn, Instant now, int staffCount) {
        return switch (surcharge.getSurchargeType()) {
            case NIGHT -> {
                int hour = startVn.getHour();
                yield hour >= 22 || hour < 6;
            }
            case WEEKEND -> {
                DayOfWeek dow = startVn.getDayOfWeek();
                yield dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
            }
            case HOLIDAY -> {
                Object dates = surcharge.getRule().get("dates");
                if (dates instanceof List<?> list) {
                    String iso = startVn.toLocalDate().toString();
                    yield list.stream().map(String::valueOf).anyMatch(iso::equals);
                }
                yield false;
            }
            case URGENT -> {
                long minutesLead = Duration.between(now, startVn.toInstant()).toMinutes();
                yield minutesLead >= 0 && minutesLead < 240;
            }
            case TWO_STAFF -> staffCount >= 2;
        };
    }
}
