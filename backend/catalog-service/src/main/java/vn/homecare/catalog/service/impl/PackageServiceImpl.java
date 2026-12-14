package vn.homecare.catalog.service.impl;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.catalog.dto.request.UpsertServicePackageRequest;
import vn.homecare.catalog.dto.response.ServicePackageResponse;
import vn.homecare.catalog.entity.CareService;
import vn.homecare.catalog.entity.ServicePackage;
import vn.homecare.catalog.mapper.PricingMapper;
import vn.homecare.catalog.repository.CareServiceRepository;
import vn.homecare.catalog.repository.ServicePackageRepository;
import vn.homecare.catalog.service.PackageService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

@Service
public class PackageServiceImpl implements PackageService {

    private final ServicePackageRepository servicePackageRepository;
    private final CareServiceRepository careServiceRepository;
    private final PricingMapper pricingMapper;
    private final AuditEventRecorder auditEventRecorder;

    public PackageServiceImpl(
            ServicePackageRepository servicePackageRepository,
            CareServiceRepository careServiceRepository,
            PricingMapper pricingMapper,
            AuditEventRecorder auditEventRecorder) {
        this.servicePackageRepository = servicePackageRepository;
        this.careServiceRepository = careServiceRepository;
        this.pricingMapper = pricingMapper;
        this.auditEventRecorder = auditEventRecorder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServicePackageResponse> listPackages(UUID careServiceId, boolean includeHidden) {
        List<ServicePackage> packages;
        if (careServiceId != null) {
            packages = servicePackageRepository.findByCareServiceIdAndVisibleTrue(careServiceId);
        } else {
            packages = includeHidden
                    ? servicePackageRepository.findAllByOrderByNameAsc()
                    : servicePackageRepository.findByVisibleTrueOrderByDiscountBpsDesc();
        }
        Map<UUID, String> names = careServiceRepository.findAll().stream()
                .collect(Collectors.toMap(CareService::getId, CareService::getName));
        return packages.stream()
                .map(pkg -> pricingMapper.toPackageResponse(pkg, names.getOrDefault(pkg.getCareServiceId(), "")))
                .toList();
    }

    @Override
    @Transactional
    public ServicePackageResponse upsert(UpsertServicePackageRequest request) {
        CareService service = careServiceRepository
                .findById(request.careServiceId())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ gốc cho gói dài hạn."));
        String normalizedCode = request.code().trim().toUpperCase();
        ServicePackage pkg = request.id() != null
                ? servicePackageRepository
                        .findById(request.id())
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND, "PACKAGE_NOT_FOUND", "Không tìm thấy gói dịch vụ."))
                : servicePackageRepository.findByCode(normalizedCode).orElseGet(ServicePackage::new);

        pkg.setCode(normalizedCode);
        pkg.setName(request.name().trim());
        pkg.setCareServiceId(service.getId());
        pkg.setSessionCount(request.sessionCount());
        pkg.setHoursPerSession(request.hoursPerSession());
        pkg.setValidityDays(request.validityDays());
        pkg.setDiscountBps(request.discountBps());
        pkg.setPaymentCycle(request.paymentCycle());
        pkg.setRefundPolicyNote(request.refundPolicyNote());
        pkg.setVisible(request.visible());

        ServicePackage saved = servicePackageRepository.save(pkg);
        auditEventRecorder.record("SERVICE_PACKAGE_UPSERTED", "ServicePackage", saved.getId(), saved.getCode());
        return pricingMapper.toPackageResponse(saved, service.getName());
    }
}
