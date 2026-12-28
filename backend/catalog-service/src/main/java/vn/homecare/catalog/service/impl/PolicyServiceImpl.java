package vn.homecare.catalog.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.catalog.dto.request.CreatePolicyVersionRequest;
import vn.homecare.catalog.dto.response.PolicyVersionResponse;
import vn.homecare.catalog.entity.PolicyStatus;
import vn.homecare.catalog.entity.PolicyVersion;
import vn.homecare.catalog.event.CatalogPolicyChangedEvent;
import vn.homecare.catalog.mapper.PolicyMapper;
import vn.homecare.catalog.repository.PolicyVersionRepository;
import vn.homecare.catalog.security.CatalogActorResolver;
import vn.homecare.catalog.service.PolicyService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@Service
public class PolicyServiceImpl implements PolicyService {

    private static final String EVENT_POLICY_CHANGED = "catalog.policy-changed";

    private static final Map<String, int[]> OPERATIONAL_BOUNDS = Map.of(
            "maxShiftHours", new int[] {4, 12},
            "matchingRadiusKm", new int[] {1, 50},
            "offerTimeoutMinutes", new int[] {3, 60},
            "reputationMinThreshold", new int[] {50, 95},
            "replacementVoucherPercent", new int[] {1, 100},
            "replacementVoucherCapVnd", new int[] {1, 1_000_000},
            "replacementVoucherValidDays", new int[] {1, 365});

    private final PolicyVersionRepository policyVersionRepository;
    private final PolicyMapper policyMapper;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AuditEventRecorder auditEventRecorder;

    public PolicyServiceImpl(
            PolicyVersionRepository policyVersionRepository,
            PolicyMapper policyMapper,
            OutboxEventRecorder outboxEventRecorder,
            AuditEventRecorder auditEventRecorder) {
        this.policyVersionRepository = policyVersionRepository;
        this.policyMapper = policyMapper;
        this.outboxEventRecorder = outboxEventRecorder;
        this.auditEventRecorder = auditEventRecorder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PolicyVersionResponse> listPolicies() {
        return policyVersionRepository.findAllByOrderByPolicyVersionDesc().stream()
                .map(policyMapper::toPolicyResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PolicyVersionResponse getActiveOrByVersion(Integer version) {
        PolicyVersion policy = version != null
                ? policyVersionRepository
                        .findByPolicyVersion(version)
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND, "POLICY_NOT_FOUND", "Không tìm thấy phiên bản chính sách."))
                : policyVersionRepository
                        .findFirstByStatusOrderByPolicyVersionDesc(PolicyStatus.ACTIVE)
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND, "POLICY_NOT_FOUND", "Chưa có chính sách ACTIVE."));
        return policyMapper.toPolicyResponse(policy);
    }

    @Override
    @Transactional
    public PolicyVersionResponse createVersion(Jwt jwt, CreatePolicyVersionRequest request) {
        int minCommission = request.commissionBpsByLevel().values().stream()
                .mapToInt(Integer::intValue)
                .min()
                .orElse(0);
        // OQ-041: hospital share is deducted from platform commission and cannot exceed any level's commission.
        if (request.defaultHospitalShareBps() > minCommission) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "HOSPITAL_SHARE_EXCEEDS_COMMISSION",
                    "Tỷ lệ chia bệnh viện mặc định không được vượt hoa hồng nền tảng thấp nhất.");
        }

        Map<String, Integer> mergedParams = new HashMap<>();
        policyVersionRepository
                .findFirstByStatusOrderByPolicyVersionDesc(PolicyStatus.ACTIVE)
                .ifPresent(active -> {
                    if (!request.effectiveFrom().isAfter(active.getEffectiveFrom())) {
                        throw new BusinessException(
                                HttpStatus.CONFLICT,
                                "POLICY_OVERLAP",
                                "Ngày hiệu lực phiên bản mới phải sau phiên bản đang áp dụng.");
                    }
                    mergedParams.putAll(active.getOperationalParams());
                    active.setStatus(PolicyStatus.EXPIRED);
                    policyVersionRepository.save(active);
                });

        if (request.operationalParams() != null) {
            validateOperationalParams(request.operationalParams());
            mergedParams.putAll(request.operationalParams());
        }

        int nextVersion = policyVersionRepository.findMaxPolicyVersion() + 1;
        PolicyVersion policy = new PolicyVersion();
        policy.setPolicyVersion(nextVersion);
        policy.setCancelRules(new HashMap<>(request.cancelRules()));
        policy.setCommissionBpsByLevel(new HashMap<>(request.commissionBpsByLevel()));
        policy.setDefaultHospitalShareBps(request.defaultHospitalShareBps());
        policy.setPlatformFeeVnd(request.platformFeeVnd());
        policy.setNoShowFeeVnd(request.noShowFeeVnd());
        policy.setPayoutHoldHours(request.payoutHoldHours());
        policy.setOperationalParams(mergedParams);
        policy.setEffectiveFrom(request.effectiveFrom());
        policy.setStatus(PolicyStatus.ACTIVE);
        policy.setCreatedBy(CatalogActorResolver.actorLabel(jwt));
        policy.setChangeNote(request.changeNote());

        PolicyVersion saved = policyVersionRepository.save(policy);
        outboxEventRecorder.record(
                "PolicyVersion",
                saved.getId(),
                EVENT_POLICY_CHANGED,
                new CatalogPolicyChangedEvent(
                        saved.getPolicyVersion(), "POLICY_VERSION_CREATED", null, false, saved.getEffectiveFrom()));
        auditEventRecorder.record(
                "POLICY_VERSION_CREATED",
                "PolicyVersion",
                saved.getId(),
                "v" + saved.getPolicyVersion() + ": " + String.valueOf(saved.getChangeNote()));
        return policyMapper.toPolicyResponse(saved);
    }

    private static void validateOperationalParams(Map<String, Integer> params) {
        for (Map.Entry<String, Integer> entry : params.entrySet()) {
            int[] bounds = OPERATIONAL_BOUNDS.get(entry.getKey());
            Integer value = entry.getValue();
            if (value == null || (bounds != null && (value < bounds[0] || value > bounds[1]))) {
                throw new BusinessException(
                        HttpStatus.BAD_REQUEST,
                        "PARAM_OUT_OF_RANGE",
                        "Tham số vận hành " + entry.getKey() + " nằm ngoài ngưỡng cho phép.");
            }
        }
    }
}
