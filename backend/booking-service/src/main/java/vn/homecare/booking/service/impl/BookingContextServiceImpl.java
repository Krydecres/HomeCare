package vn.homecare.booking.service.impl;

import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import vn.homecare.booking.client.CareContextView;
import vn.homecare.booking.client.CatalogPricingClient;
import vn.homecare.booking.client.CustomerContextClient;
import vn.homecare.booking.client.PolicyVersionView;
import vn.homecare.booking.client.PriceQuoteQuery;
import vn.homecare.booking.client.PriceQuoteView;
import vn.homecare.booking.client.ServiceAreaView;
import vn.homecare.booking.client.ServiceRequirementView;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.BookingContextService;
import vn.homecare.common.exception.BusinessException;

/** Resilience4j-wrapped calls to customer-service and catalog-service plus shared readiness checks. */
@Service
public class BookingContextServiceImpl implements BookingContextService {

    private final CustomerContextClient customerContextClient;
    private final CatalogPricingClient catalogPricingClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakers;

    public BookingContextServiceImpl(
            CustomerContextClient customerContextClient,
            CatalogPricingClient catalogPricingClient,
            CircuitBreakerFactory<?, ?> circuitBreakers) {
        this.customerContextClient = customerContextClient;
        this.catalogPricingClient = catalogPricingClient;
        this.circuitBreakers = circuitBreakers;
    }

    @Override
    public CareContextView requireAccessibleCareContext(Jwt jwt, UUID careRecipientId) {
        CareContextView context = call(
                "customer-service",
                () -> customerContextClient.getCareContext(careRecipientId),
                "CARE_RECIPIENT_NOT_FOUND",
                "Không tìm thấy hồ sơ người được chăm sóc.",
                "CUSTOMER_SERVICE_UNAVAILABLE",
                "Không thể kiểm tra hồ sơ người được chăm sóc lúc này.");

        if (!BookingActor.hasRole(jwt, "DISPATCHER") && !BookingActor.hasRole(jwt, "ADMIN")) {
            UUID actorId = BookingActor.accountId(jwt);
            UUID ownerAccountId =
                    context.customerAccountId() != null ? context.customerAccountId() : context.ownerCustomerId();
            if (ownerAccountId != null && !ownerAccountId.equals(actorId)) {
                throw new BusinessException(
                        HttpStatus.FORBIDDEN,
                        "ACCESS_DENIED",
                        "Bạn không có quyền đặt lịch cho hồ sơ người được chăm sóc này.");
            }
        }
        return context;
    }

    @Override
    public void validateRecipientReadiness(CareContextView context) {
        if (!context.careConsentGranted()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "CONSENT_MISSING",
                    "Hồ sơ chưa có sự đồng ý xử lý dữ liệu và chăm sóc của người được chăm sóc / giám hộ.");
        }
        if (context.emergencyContacts() == null || context.emergencyContacts().isEmpty()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "EMERGENCY_CONTACT_REQUIRED",
                    "Hồ sơ cần ít nhất 1 liên hệ khẩn cấp trước khi đặt lịch.");
        }
        if (context.wardCode() == null || context.wardCode().isBlank()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT, "OUTSIDE_SERVICE_AREA", "Hồ sơ chưa có địa chỉ chăm sóc hợp lệ.");
        }
    }

    @Override
    public void validateServiceAreaActive(String wardCode) {
        ServiceAreaView area = call(
                "catalog-service",
                () -> catalogPricingClient.getServiceArea(wardCode),
                "OUTSIDE_SERVICE_AREA",
                "Địa chỉ chăm sóc hiện nằm ngoài khu vực phục vụ.",
                "CATALOG_SERVICE_UNAVAILABLE",
                "Không thể kiểm tra khu vực phục vụ lúc này.");
        if (!"ACTIVE".equalsIgnoreCase(area.status())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "OUTSIDE_SERVICE_AREA",
                    "Khu vực chăm sóc hiện chưa hoạt động hoặc đang tạm ngưng.");
        }
    }

    @Override
    public ServiceRequirementView requireServiceRequirements(UUID careServiceId) {
        return call(
                "catalog-service",
                () -> catalogPricingClient.getServiceRequirements(careServiceId),
                "SERVICE_NOT_FOUND",
                "Không tìm thấy dịch vụ chăm sóc.",
                "CATALOG_SERVICE_UNAVAILABLE",
                "Không thể lấy thông tin dịch vụ lúc này.");
    }

    @Override
    public void validateLocationCompatibility(
            CareContextView context, ServiceRequirementView requirements, String bookingType) {
        boolean isHospitalLocation = "HOSPITAL".equalsIgnoreCase(context.locationType());
        boolean isHospitalSittingType = "HOSPITAL_SITTING".equalsIgnoreCase(bookingType)
                || "HOSPITAL_SITTING".equalsIgnoreCase(requirements.category());

        if ("HOSPITAL_SITTING".equalsIgnoreCase(bookingType) && !isHospitalLocation) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SERVICE_NOT_ALLOWED_AT_LOCATION",
                    "Đặt trông bệnh chỉ áp dụng cho hồ sơ có địa điểm là Bệnh viện.");
        }
        if (isHospitalLocation && requirements.requiresMedical() && !isHospitalSittingType) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "SERVICE_NOT_ALLOWED_AT_LOCATION",
                    "Tại bệnh viện chỉ được đặt dịch vụ trông bệnh sinh hoạt, không thực hiện thủ thuật y tế.");
        }
    }

    @Override
    public PriceQuoteView calculatePriceQuote(PriceQuoteQuery query) {
        return call(
                "catalog-service",
                () -> catalogPricingClient.quote(query),
                "SERVICE_NOT_FOUND",
                "Không thể tính báo giá cho dịch vụ hoặc mã khuyến mãi này.",
                "CATALOG_SERVICE_UNAVAILABLE",
                "Không thể tính báo giá lúc này.");
    }

    @Override
    public PolicyVersionView getActivePolicy() {
        return call(
                "catalog-service",
                () -> catalogPricingClient.getActivePolicy(null),
                "POLICY_NOT_FOUND",
                "Chưa có chính sách vận hành đang áp dụng.",
                "CATALOG_SERVICE_UNAVAILABLE",
                "Không thể tải chính sách hủy lúc này.");
    }

    private <T> T call(
            String serviceName,
            Supplier<T> supplier,
            String notFoundCode,
            String notFoundMessage,
            String unavailableCode,
            String unavailableMessage) {
        return circuitBreakers.create(serviceName).run(supplier::get, error -> {
            if (error instanceof BusinessException be) {
                throw be;
            }
            if (error instanceof HttpClientErrorException.NotFound) {
                throw new BusinessException(HttpStatus.NOT_FOUND, notFoundCode, notFoundMessage);
            }
            if (error instanceof HttpClientErrorException hce
                    && (hce.getStatusCode().value() == 400
                            || hce.getStatusCode().value() == 422)) {
                throw new BusinessException(HttpStatus.UNPROCESSABLE_CONTENT, notFoundCode, notFoundMessage);
            }
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, unavailableCode, unavailableMessage);
        });
    }
}
