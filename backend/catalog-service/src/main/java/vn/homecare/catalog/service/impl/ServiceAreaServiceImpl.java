package vn.homecare.catalog.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.catalog.dto.request.RegisterAreaInterestRequest;
import vn.homecare.catalog.dto.request.UpsertServiceAreaRequest;
import vn.homecare.catalog.dto.response.AreaInterestResponse;
import vn.homecare.catalog.dto.response.ServiceAreaResponse;
import vn.homecare.catalog.entity.AreaStatus;
import vn.homecare.catalog.entity.ServiceArea;
import vn.homecare.catalog.entity.ServiceAreaWaitlist;
import vn.homecare.catalog.event.CatalogPolicyChangedEvent;
import vn.homecare.catalog.mapper.PolicyMapper;
import vn.homecare.catalog.repository.ServiceAreaRepository;
import vn.homecare.catalog.repository.ServiceAreaWaitlistRepository;
import vn.homecare.catalog.security.CatalogActorResolver;
import vn.homecare.catalog.service.ServiceAreaService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@Service
public class ServiceAreaServiceImpl implements ServiceAreaService {

    private static final String EVENT_POLICY_CHANGED = "catalog.policy-changed";

    private final ServiceAreaRepository serviceAreaRepository;
    private final ServiceAreaWaitlistRepository waitlistRepository;
    private final PolicyMapper policyMapper;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public ServiceAreaServiceImpl(
            ServiceAreaRepository serviceAreaRepository,
            ServiceAreaWaitlistRepository waitlistRepository,
            PolicyMapper policyMapper,
            OutboxEventRecorder outboxEventRecorder,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.serviceAreaRepository = serviceAreaRepository;
        this.waitlistRepository = waitlistRepository;
        this.policyMapper = policyMapper;
        this.outboxEventRecorder = outboxEventRecorder;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceAreaResponse> listAreas() {
        return serviceAreaRepository.findAllByOrderByProvinceCodeAscNameAsc().stream()
                .map(a -> policyMapper.toAreaResponse(a, waitlistRepository.countByWardCode(a.getWardCode())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ServiceAreaResponse getByWardCode(String wardCode) {
        ServiceArea area = serviceAreaRepository
                .findByWardCode(wardCode.trim().toUpperCase())
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SERVICE_AREA_NOT_FOUND", "Không tìm thấy khu vực phục vụ."));
        return policyMapper.toAreaResponse(area, waitlistRepository.countByWardCode(area.getWardCode()));
    }

    @Override
    @Transactional
    public ServiceAreaResponse upsertArea(String wardCode, UpsertServiceAreaRequest request) {
        String normalizedWard = wardCode.trim().toUpperCase();
        AreaStatus targetStatus = AreaStatus.valueOf(request.status());
        if (targetStatus == AreaStatus.SUSPENDED
                && (request.suspensionReason() == null
                        || request.suspensionReason().isBlank())) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    "SUSPENSION_REASON_REQUIRED",
                    "Tạm ngưng khu vực bắt buộc phải ghi rõ lý do.");
        }

        ServiceArea area = serviceAreaRepository.findByWardCode(normalizedWard).orElseGet(ServiceArea::new);
        area.setWardCode(normalizedWard);
        area.setProvinceCode(request.provinceCode().trim().toUpperCase());
        area.setProvinceName(request.provinceName().trim());
        area.setName(request.name().trim());
        area.setStatus(targetStatus);
        area.setCenterLat(request.centerLat());
        area.setCenterLng(request.centerLng());
        area.setRadiusMeters(request.radiusMeters());
        area.setBoundaryGeojson(request.boundaryGeojson());
        area.setSuspensionReason(targetStatus == AreaStatus.SUSPENDED ? request.suspensionReason() : null);
        area.setSuspendedUntil(targetStatus == AreaStatus.SUSPENDED ? request.suspendedUntil() : null);
        area.setEmergencySuspension(targetStatus == AreaStatus.SUSPENDED && request.emergencySuspension());

        ServiceArea saved = serviceAreaRepository.save(area);
        String action =
                saved.isEmergencySuspension() ? "SERVICE_AREA_EMERGENCY_SUSPENDED" : "SERVICE_AREA_STATUS_UPDATED";
        auditEventRecorder.record(
                action,
                "ServiceArea",
                saved.getId(),
                saved.getSuspensionReason() != null
                        ? saved.getSuspensionReason()
                        : saved.getStatus().name());

        outboxEventRecorder.record(
                "ServiceArea",
                saved.getId(),
                EVENT_POLICY_CHANGED,
                new CatalogPolicyChangedEvent(
                        0,
                        saved.isEmergencySuspension() ? "AREA_EMERGENCY_SUSPENDED" : "AREA_UPDATED",
                        saved.getWardCode(),
                        saved.isEmergencySuspension(),
                        Instant.now(clock)));

        return policyMapper.toAreaResponse(saved, waitlistRepository.countByWardCode(saved.getWardCode()));
    }

    @Override
    @Transactional
    public AreaInterestResponse registerInterest(String wardCode, Jwt jwt, RegisterAreaInterestRequest request) {
        String normalizedWard = wardCode.trim().toUpperCase();
        ServiceArea area = serviceAreaRepository
                .findByWardCode(normalizedWard)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "SERVICE_AREA_NOT_FOUND", "Không tìm thấy khu vực phục vụ."));
        if (area.getStatus() == AreaStatus.ACTIVE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "AREA_ALREADY_ACTIVE", "Khu vực này đã hoạt động, bạn có thể đặt lịch ngay.");
        }
        UUID accountId = CatalogActorResolver.accountId(jwt);
        ServiceAreaWaitlist entry = waitlistRepository
                .findByWardCodeAndAccountId(normalizedWard, accountId)
                .orElseGet(ServiceAreaWaitlist::new);
        entry.setWardCode(normalizedWard);
        entry.setAccountId(accountId);
        entry.setCareServiceCode(request != null ? request.careServiceCode() : null);
        entry.setNote(request != null ? request.note() : null);
        ServiceAreaWaitlist saved = waitlistRepository.save(entry);
        return new AreaInterestResponse(
                saved.getId(), saved.getWardCode(), saved.getCareServiceCode(), saved.getCreatedAt());
    }
}
