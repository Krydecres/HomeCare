package vn.homecare.caregiver.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.dto.request.ChangePartnerStatusRequest;
import vn.homecare.caregiver.dto.request.CreatePartnerContractRequest;
import vn.homecare.caregiver.dto.request.CreatePartnerOrgRequest;
import vn.homecare.caregiver.dto.request.InvitePartnerApproverRequest;
import vn.homecare.caregiver.dto.request.PartnerOrgSearchRequest;
import vn.homecare.caregiver.dto.response.AffiliationContractResponse;
import vn.homecare.caregiver.dto.response.PartnerApproverResponse;
import vn.homecare.caregiver.dto.response.PartnerContractResponse;
import vn.homecare.caregiver.dto.response.PartnerOrgOptionResponse;
import vn.homecare.caregiver.dto.response.PartnerOrgResponse;
import vn.homecare.caregiver.dto.response.PartnerOrgSummaryResponse;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CheckType;
import vn.homecare.caregiver.entity.PartnerApprover;
import vn.homecare.caregiver.entity.PartnerContract;
import vn.homecare.caregiver.entity.PartnerOrgStatus;
import vn.homecare.caregiver.entity.PartnerOrganization;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.CaregiverSuspensionRepository;
import vn.homecare.caregiver.repository.PartnerApproverRepository;
import vn.homecare.caregiver.repository.PartnerContractRepository;
import vn.homecare.caregiver.repository.PartnerOrganizationRepository;
import vn.homecare.caregiver.repository.StaffAffiliationRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

@Service
public class PartnerOrganizationServiceImpl implements vn.homecare.caregiver.service.PartnerOrganizationService {
    private final PartnerOrganizationRepository partnerRepository;
    private final PartnerContractRepository contractRepository;
    private final PartnerApproverRepository approverRepository;
    private final CaregiverRepository caregiverRepository;
    private final StaffAffiliationRepository affiliationRepository;
    private final VerificationCheckRepository checkRepository;
    private final CaregiverSuspensionRepository suspensionRepository;
    private final AuditEventRecorder audit;
    private final OutboxEventRecorder outbox;

    public PartnerOrganizationServiceImpl(
            PartnerOrganizationRepository partnerRepository,
            PartnerContractRepository contractRepository,
            PartnerApproverRepository approverRepository,
            CaregiverRepository caregiverRepository,
            StaffAffiliationRepository affiliationRepository,
            VerificationCheckRepository checkRepository,
            CaregiverSuspensionRepository suspensionRepository,
            AuditEventRecorder audit,
            OutboxEventRecorder outbox) {
        this.partnerRepository = partnerRepository;
        this.contractRepository = contractRepository;
        this.approverRepository = approverRepository;
        this.caregiverRepository = caregiverRepository;
        this.affiliationRepository = affiliationRepository;
        this.checkRepository = checkRepository;
        this.suspensionRepository = suspensionRepository;
        this.audit = audit;
        this.outbox = outbox;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PartnerOrgOptionResponse> activeOptions() {
        return partnerRepository.findByStatusOrderByNameAsc(PartnerOrgStatus.ACTIVE).stream()
                .map(p -> new PartnerOrgOptionResponse(p.getId(), p.getName(), p.getAddress()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PartnerOrgSummaryResponse> search(PartnerOrgSearchRequest request) {
        String query = request.query() == null ? "" : request.query().strip();
        int page = Math.max(0, request.page()), size = Math.min(Math.max(request.size(), 1), 100);
        return partnerRepository.findAll().stream()
                .filter(p -> query.isBlank()
                        || p.getName().toLowerCase().contains(query.toLowerCase())
                        || p.getTaxCode().contains(query))
                .filter(p -> request.status() == null || p.getStatus().name().equalsIgnoreCase(request.status()))
                .sorted(java.util.Comparator.comparing(PartnerOrganization::getName))
                .skip((long) page * size)
                .limit(size)
                .map(p -> new PartnerOrgSummaryResponse(
                        p.getId(),
                        p.getName(),
                        p.getTaxCode(),
                        p.getStatus().name(),
                        p.getAddress(),
                        caregiverRepository.countByPartnerOrgIdAndStatus(
                                p.getId(), vn.homecare.caregiver.entity.CaregiverStatus.ACTIVE)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PartnerOrgResponse get(UUID id) {
        return toResponse(requirePartner(id));
    }

    @Override
    @Transactional
    public PartnerOrgResponse create(UUID adminId, CreatePartnerOrgRequest request) {
        if (partnerRepository.findByTaxCode(request.taxCode()).isPresent())
            throw new BusinessException(
                    HttpStatus.CONFLICT, "PARTNER_TAX_CODE_DUPLICATE", "Mã số thuế đã được đăng ký.");
        PartnerOrganization p = new PartnerOrganization();
        p.setName(request.name().strip());
        p.setTaxCode(request.taxCode().strip());
        p.setLicenseNumber(request.licenseNumber());
        p.setLicenseFileKey(request.licenseFileKey());
        p.setAddress(request.address().strip());
        p.setLicenseExpiresAt(parseDate(request.licenseExpiresAt()));
        p.setLatitude(request.latitude());
        p.setLongitude(request.longitude());
        p.setContactName(request.contactName());
        p.setContactPhone(request.contactPhone());
        p.setBankAccount(request.bankAccount());
        p.setStatus(PartnerOrgStatus.PENDING_VERIFICATION);
        PartnerOrganization saved = partnerRepository.save(p);
        audit.record("PARTNER_ORG_CREATED", "PartnerOrganization", saved.getId(), "Admin created");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PartnerContractResponse createContract(UUID adminId, UUID id, CreatePartnerContractRequest request) {
        PartnerOrganization partner = requirePartner(id);
        if (request.effectiveTo() != null && request.effectiveTo().isBefore(request.effectiveFrom()))
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "CONTRACT_DATE_RANGE_INVALID", "Ngày kết thúc phải sau ngày hiệu lực.");
        int version = contractRepository
                .findFirstByPartnerOrgIdOrderByContractVersionDesc(id)
                .map(c -> c.getContractVersion() + 1)
                .orElse(1);
        PartnerContract contract = new PartnerContract();
        contract.setPartnerOrgId(partner.getId());
        contract.setContractVersion(version);
        contract.setHospitalShareBps(request.hospitalShareBps());
        contract.setEffectiveFrom(request.effectiveFrom());
        contract.setEffectiveTo(request.effectiveTo());
        PartnerContract saved = contractRepository.save(contract);
        audit.record("PARTNER_CONTRACT_CREATED", "PartnerOrganization", id, "Version " + version);
        return new PartnerContractResponse(
                saved.getId(),
                saved.getContractVersion(),
                saved.getHospitalShareBps(),
                saved.getEffectiveFrom(),
                saved.getEffectiveTo());
    }

    @Override
    @Transactional
    public PartnerApproverResponse inviteApprover(UUID adminId, UUID id, InvitePartnerApproverRequest request) {
        PartnerOrganization partner = requirePartner(id);
        PartnerApprover approver = new PartnerApprover();
        approver.setPartnerOrgId(id);
        approver.setEmail(request.email().strip().toLowerCase(java.util.Locale.ROOT));
        approver.setFullName(request.fullName().strip());
        approver.setInvitedAt(Instant.now());
        // Never grant a privileged role from an invitation request. Identity must bind the
        // invitation to a verified account and complete MFA before a separate acceptance flow.
        approver.setAccountId(null);
        approver.setActive(false);
        PartnerApprover saved = approverRepository.save(approver);
        outbox.record(
                "PartnerOrganization",
                id,
                "partner.approver-invited",
                Map.of("partnerOrgId", id, "invitationId", saved.getId()));
        audit.record("PARTNER_APPROVER_INVITED", "PartnerOrganization", id, "Pending verified acceptance");
        return new PartnerApproverResponse(
                saved.getId(),
                saved.getPartnerOrgId(),
                saved.getAccountId(),
                saved.isActive(),
                saved.getInvitedAt(),
                saved.getRevokedAt());
    }

    @Override
    @Transactional
    public PartnerOrgResponse changeStatus(UUID adminId, UUID id, ChangePartnerStatusRequest request) {
        PartnerOrganization p = requirePartner(id);
        PartnerOrgStatus next;
        try {
            next = PartnerOrgStatus.valueOf(request.status().toUpperCase(java.util.Locale.ROOT));
        } catch (RuntimeException ex) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "PARTNER_STATUS_INVALID", "Trạng thái đối tác không hợp lệ.");
        }
        if (next == PartnerOrgStatus.ACTIVE) {
            if (p.getLicenseNumber() == null
                    || p.getLicenseExpiresAt() == null
                    || p.getLicenseExpiresAt().isBefore(LocalDate.now()))
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "PARTNER_LICENSE_INVALID",
                        "Cơ sở cần giấy phép hoạt động còn hạn trước khi kích hoạt.");
            if (approverRepository.countByPartnerOrgIdAndActiveTrue(id) < 2)
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "PARTNER_APPROVERS_INCOMPLETE",
                        "Cơ sở cần tối thiểu hai người duyệt đã xác minh trước khi kích hoạt.");
        }
        p.setStatus(next);
        PartnerOrganization saved = partnerRepository.save(p);
        if (next == PartnerOrgStatus.SUSPENDED) {
            Instant sevenDaysAgo = Instant.now().minus(java.time.Duration.ofDays(7));
            var recent = affiliationRepository.findByPartnerOrgIdAndStatusOrderByCreatedAtDesc(id, "ACTIVE").stream()
                    .filter(a -> a.getApprovedAt() != null && !a.getApprovedAt().isBefore(sevenDaysAgo))
                    .toList();
            for (var affiliation : recent) {
                affiliation.setStatus("PENDING");
                affiliation.setApprovedAt(null);
                affiliation.setApprovedBy(null);
                affiliationRepository.save(affiliation);
                caregiverRepository.findById(affiliation.getCaregiverId()).ifPresent(caregiver -> {
                    caregiver.setStatus(CaregiverStatus.AWAITING_PARTNER_APPROVAL);
                    caregiverRepository.save(caregiver);
                });
            }
            if (!recent.isEmpty()) {
                audit.record(
                        "PARTNER_APPROVALS_FLAGGED_FOR_REVIEW", "PartnerOrganization", id, "Count=" + recent.size());
            }
        }
        audit.record("PARTNER_ORG_STATUS_CHANGED", "PartnerOrganization", id, next + ":" + request.reason());
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> internalStatus(UUID id) {
        PartnerOrganization p = requirePartner(id);
        return Map.of("id", p.getId(), "status", p.getStatus().name());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> approverAccountIds(UUID partnerOrgId) {
        if (partnerRepository
                .findById(partnerOrgId)
                .map(PartnerOrganization::getStatus)
                .filter(status -> status == PartnerOrgStatus.ACTIVE)
                .isEmpty()) return List.of();
        return approverRepository.findByPartnerOrgIdAndActiveTrue(partnerOrgId).stream()
                .map(PartnerApprover::getAccountId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AffiliationContractResponse affiliationContract(UUID caregiverId) {
        var affiliation = affiliationRepository
                .findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiverId, "ACTIVE")
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "NO_ACTIVE_AFFILIATION",
                        "Nhân viên không có liên kết bệnh viện đang hoạt động."));
        LocalDate today = LocalDate.now(java.time.Clock.systemUTC());
        var contract =
                contractRepository.findByPartnerOrgIdOrderByContractVersionDesc(affiliation.getPartnerOrgId()).stream()
                        .filter(item -> !item.getEffectiveFrom().isAfter(today))
                        .filter(item -> item.getEffectiveTo() == null
                                || !item.getEffectiveTo().isBefore(today))
                        .findFirst()
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND,
                                "NO_ACTIVE_AFFILIATION",
                                "Cơ sở đối tác chưa có hợp đồng đang hiệu lực."));
        var caregiver = caregiverRepository
                .findById(caregiverId)
                .orElseThrow(() ->
                        new BusinessException(HttpStatus.NOT_FOUND, "CAREGIVER_NOT_FOUND", "Nhân viên không tồn tại."));
        return new AffiliationContractResponse(
                caregiverId,
                caregiver.getAccountId(),
                caregiver.getFullName(),
                caregiver.getLevel().name(),
                affiliation.getPartnerOrgId(),
                requirePartner(affiliation.getPartnerOrgId()).getName(),
                contract.getHospitalShareBps(),
                checkRepository.findByCaregiverId(caregiverId).stream()
                        .anyMatch(
                                check -> check.getCheckType() == CheckType.EKYC && "MATCHED".equals(check.getResult())),
                (caregiver.getStatus() == CaregiverStatus.SUSPENDED || caregiver.getStatus() == CaregiverStatus.REVOKED)
                        && suspensionRepository
                                .findFirstByCaregiverIdOrderBySuspendedAtDesc(caregiverId)
                                .map(suspension -> suspension
                                        .getReasonCode()
                                        .toUpperCase(java.util.Locale.ROOT)
                                        .contains("FRAUD"))
                                .orElse(false));
    }

    private PartnerOrganization requirePartner(UUID id) {
        return partnerRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "PARTNER_ORG_NOT_FOUND", "Không tìm thấy cơ sở đối tác."));
    }

    private static LocalDate parseDate(String value) {
        try {
            return value == null || value.isBlank() ? null : LocalDate.parse(value);
        } catch (RuntimeException ex) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "PARTNER_LICENSE_DATE_INVALID", "Ngày hết hạn giấy phép không hợp lệ.");
        }
    }

    private static PartnerOrgResponse toResponse(PartnerOrganization p) {
        return new PartnerOrgResponse(
                p.getId(),
                p.getName(),
                p.getTaxCode(),
                p.getLicenseNumber(),
                p.getLicenseExpiresAt(),
                p.getAddress(),
                p.getLatitude(),
                p.getLongitude(),
                p.getStatus().name(),
                p.getContactName(),
                maskPhone(p.getContactPhone()),
                maskValue(p.getBankAccount()));
    }

    private static String maskPhone(String value) {
        return value == null || value.length() < 4 ? null : "••••" + value.substring(value.length() - 4);
    }

    private static String maskValue(String value) {
        return value == null || value.length() < 4 ? null : "••••" + value.substring(value.length() - 4);
    }
}
