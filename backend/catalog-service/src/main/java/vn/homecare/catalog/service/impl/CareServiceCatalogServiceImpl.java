package vn.homecare.catalog.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.catalog.dto.request.ServiceSearchRequest;
import vn.homecare.catalog.dto.request.UpsertCareServiceRequest;
import vn.homecare.catalog.dto.response.CareServiceDetailResponse;
import vn.homecare.catalog.dto.response.CareServiceSummaryResponse;
import vn.homecare.catalog.dto.response.ServicePackageResponse;
import vn.homecare.catalog.dto.response.ServicePriceResponse;
import vn.homecare.catalog.dto.response.ServiceRequirementResponse;
import vn.homecare.catalog.dto.response.SurchargeResponse;
import vn.homecare.catalog.entity.CareService;
import vn.homecare.catalog.entity.ServiceCategory;
import vn.homecare.catalog.entity.ServicePrice;
import vn.homecare.catalog.mapper.CareServiceMapper;
import vn.homecare.catalog.mapper.PricingMapper;
import vn.homecare.catalog.repository.CareServiceRepository;
import vn.homecare.catalog.repository.ServicePackageRepository;
import vn.homecare.catalog.repository.ServicePriceRepository;
import vn.homecare.catalog.repository.SurchargeRepository;
import vn.homecare.catalog.service.CareServiceCatalogService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

@Service
public class CareServiceCatalogServiceImpl implements CareServiceCatalogService {

    private final CareServiceRepository careServiceRepository;
    private final ServicePriceRepository servicePriceRepository;
    private final SurchargeRepository surchargeRepository;
    private final ServicePackageRepository servicePackageRepository;
    private final CareServiceMapper careServiceMapper;
    private final PricingMapper pricingMapper;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public CareServiceCatalogServiceImpl(
            CareServiceRepository careServiceRepository,
            ServicePriceRepository servicePriceRepository,
            SurchargeRepository surchargeRepository,
            ServicePackageRepository servicePackageRepository,
            CareServiceMapper careServiceMapper,
            PricingMapper pricingMapper,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.careServiceRepository = careServiceRepository;
        this.servicePriceRepository = servicePriceRepository;
        this.surchargeRepository = surchargeRepository;
        this.servicePackageRepository = servicePackageRepository;
        this.careServiceMapper = careServiceMapper;
        this.pricingMapper = pricingMapper;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CareServiceSummaryResponse> listVisible(ServiceSearchRequest filter) {
        List<CareService> services = filter != null
                        && filter.category() != null
                        && !filter.category().isBlank()
                ? careServiceRepository.findByCategoryAndVisibleTrueOrderByNameAsc(
                        parseCategory(filter.category().trim()))
                : careServiceRepository.findByVisibleTrueOrderByNameAsc();

        return services.stream()
                .filter(s -> filter == null
                        || filter.requiresMedical() == null
                        || s.isRequiresMedical() == filter.requiresMedical())
                .filter(s -> filter == null
                        || filter.wardCode() == null
                        || filter.wardCode().isBlank()
                        || s.getAllowedWardCodes().isEmpty()
                        || s.getAllowedWardCodes().contains(filter.wardCode().trim()))
                .map(this::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CareServiceSummaryResponse> listAllForAdmin() {
        return careServiceRepository.findAllByOrderByCategoryAscNameAsc().stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CareServiceDetailResponse getDetail(UUID id, boolean includeHidden) {
        CareService service = careServiceRepository
                .findById(id)
                .filter(s -> includeHidden || s.isVisible())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ chăm sóc."));
        return buildDetail(service);
    }

    @Override
    @Transactional
    public CareServiceDetailResponse create(UpsertCareServiceRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (careServiceRepository.existsByCode(normalizedCode)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "SERVICE_CODE_EXISTS", "Mã dịch vụ đã tồn tại trên hệ thống.");
        }
        validateCompetencyRules(request);

        CareService service = new CareService();
        applyFields(service, normalizedCode, request);
        CareService saved = careServiceRepository.save(service);
        auditEventRecorder.record("CARE_SERVICE_CREATED", "CareService", saved.getId(), saved.getCode());
        return buildDetail(saved);
    }

    @Override
    @Transactional
    public CareServiceDetailResponse update(UUID id, UpsertCareServiceRequest request) {
        CareService service = careServiceRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ chăm sóc."));
        String normalizedCode = request.code().trim().toUpperCase();
        careServiceRepository
                .findByCode(normalizedCode)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new BusinessException(
                            HttpStatus.CONFLICT, "SERVICE_CODE_EXISTS", "Mã dịch vụ đã tồn tại trên hệ thống.");
                });
        validateCompetencyRules(request);

        applyFields(service, normalizedCode, request);
        CareService saved = careServiceRepository.save(service);
        auditEventRecorder.record("CARE_SERVICE_UPDATED", "CareService", saved.getId(), saved.getCode());
        return buildDetail(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceRequirementResponse getRequirements(UUID id) {
        CareService service = careServiceRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ chăm sóc."));
        return careServiceMapper.toRequirement(service);
    }

    private void validateCompetencyRules(UpsertCareServiceRequest request) {
        ServiceCategory category = parseCategory(request.category());
        if (category == ServiceCategory.HOSPITAL_SITTING && request.requiresMedical()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "HOSPITAL_SITTING_NON_MEDICAL_ONLY",
                    "Dịch vụ trông bệnh tại bệnh viện chỉ được hỗ trợ sinh hoạt, không làm thủ thuật y tế (US-04-008).");
        }
        if (request.requiresMedical() && !"NURSE".equals(request.staffType())) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "MEDICAL_SERVICE_REQUIRES_NURSE",
                    "Dịch vụ y tế bắt buộc yêu cầu điều dưỡng/hộ sinh có GPHN (NURSE) theo Luật KBCB 2023.");
        }
    }

    private void applyFields(CareService service, String code, UpsertCareServiceRequest request) {
        service.setCode(code);
        service.setName(request.name().trim());
        service.setCategory(parseCategory(request.category()));
        service.setRequiresMedical(request.requiresMedical());
        service.setStaffType(request.staffType());
        service.setMinLevel(request.minLevel());
        service.setRequiredSkills(request.requiredSkills() == null ? List.of() : List.copyOf(request.requiredSkills()));
        service.setIncludedTasks(request.includedTasks() == null ? List.of() : List.copyOf(request.includedTasks()));
        service.setExcludedTasks(request.excludedTasks() == null ? List.of() : List.copyOf(request.excludedTasks()));
        service.setSuppliesPreparedBy(request.suppliesPreparedBy().trim());
        service.setMinDurationHours(request.minDurationHours());
        service.setRequiredStaffCount(request.requiredStaffCount());
        service.setRequiresPrescription(request.requiresPrescription());
        service.setAllowedWardCodes(
                request.allowedWardCodes() == null ? List.of() : List.copyOf(request.allowedWardCodes()));
        service.setDescription(request.description());
        service.setVisible(request.visible());
    }

    private CareServiceSummaryResponse toSummary(CareService service) {
        LocalDate today = LocalDate.now(clock);
        ServicePrice lowest =
                servicePriceRepository.findByCareServiceIdOrderByPriceUnitAscEffectiveFromDesc(service.getId()).stream()
                        .filter(p -> !p.getEffectiveFrom().isAfter(today)
                                && (p.getEffectiveTo() == null
                                        || !p.getEffectiveTo().isBefore(today)))
                        .min(Comparator.comparingLong(ServicePrice::getPriceVnd))
                        .orElse(null);
        long startingPrice = lowest != null ? lowest.getPriceVnd() : 0L;
        String startingUnit = lowest != null ? lowest.getPriceUnit().name() : "HOUR";
        return careServiceMapper.toSummary(service, startingPrice, startingUnit);
    }

    private CareServiceDetailResponse buildDetail(CareService service) {
        List<ServicePriceResponse> prices =
                servicePriceRepository.findByCareServiceIdOrderByPriceUnitAscEffectiveFromDesc(service.getId()).stream()
                        .map(pricingMapper::toPriceResponse)
                        .toList();
        List<SurchargeResponse> surcharges = surchargeRepository.findByActiveTrueOrderBySurchargeTypeAsc().stream()
                .map(pricingMapper::toSurchargeResponse)
                .toList();
        List<ServicePackageResponse> packages =
                servicePackageRepository.findByCareServiceIdAndVisibleTrue(service.getId()).stream()
                        .map(pkg -> pricingMapper.toPackageResponse(pkg, service.getName()))
                        .toList();
        return careServiceMapper.toDetail(service, prices, surcharges, packages);
    }

    private static ServiceCategory parseCategory(String raw) {
        try {
            return ServiceCategory.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Nhóm dịch vụ không hợp lệ.");
        }
    }
}
