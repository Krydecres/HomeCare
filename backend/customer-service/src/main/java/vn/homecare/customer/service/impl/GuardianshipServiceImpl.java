package vn.homecare.customer.service.impl;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.security.LookupHasher;
import vn.homecare.common.security.PiiMasker;
import vn.homecare.customer.dto.request.InviteGuardianRequest;
import vn.homecare.customer.dto.response.GuardianshipResponse;
import vn.homecare.customer.entity.Customer;
import vn.homecare.customer.entity.GuardianRole;
import vn.homecare.customer.entity.Guardianship;
import vn.homecare.customer.mapper.CareRecipientMapper;
import vn.homecare.customer.repository.CustomerRepository;
import vn.homecare.customer.repository.GuardianshipRepository;
import vn.homecare.customer.service.CareRecipientService;
import vn.homecare.customer.service.CustomerService;
import vn.homecare.customer.service.GuardianshipService;

@Service
public class GuardianshipServiceImpl implements GuardianshipService {

    private static final Duration INVITE_TTL = Duration.ofDays(7);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CareRecipientService careRecipientService;
    private final CustomerService customerService;
    private final CustomerRepository customerRepository;
    private final GuardianshipRepository guardianshipRepository;
    private final CareRecipientMapper careRecipientMapper;
    private final LookupHasher lookupHasher;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public GuardianshipServiceImpl(
            CareRecipientService careRecipientService,
            CustomerService customerService,
            CustomerRepository customerRepository,
            GuardianshipRepository guardianshipRepository,
            CareRecipientMapper careRecipientMapper,
            LookupHasher lookupHasher,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.careRecipientService = careRecipientService;
        this.customerService = customerService;
        this.customerRepository = customerRepository;
        this.guardianshipRepository = guardianshipRepository;
        this.careRecipientMapper = careRecipientMapper;
        this.lookupHasher = lookupHasher;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GuardianshipResponse> listGuardians(Jwt jwt, UUID careRecipientId) {
        careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.VIEWER);
        return guardianshipRepository
                .findByCareRecipientIdAndRevokedAtIsNullOrderByCreatedAtAsc(careRecipientId)
                .stream()
                .map(g -> toResponse(g, null))
                .toList();
    }

    @Override
    @Transactional
    public GuardianshipResponse invite(Jwt jwt, UUID careRecipientId, InviteGuardianRequest request) {
        careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.OWNER);
        String phone = request.phone().trim();
        String phoneHash = lookupHasher.hash(phone);
        if (guardianshipRepository.existsByCareRecipientIdAndInvitedPhoneHashAndRevokedAtIsNull(
                careRecipientId, phoneHash)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT, "ALREADY_GUARDIAN", "Số điện thoại này đã được mời hoặc đang cùng quản lý.");
        }

        byte[] raw = new byte[24];
        SECURE_RANDOM.nextBytes(raw);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        Instant now = Instant.now(clock);

        Guardianship invitation = new Guardianship();
        invitation.setCareRecipientId(careRecipientId);
        invitation.setInvitedPhone(phone);
        invitation.setInvitedPhoneHash(phoneHash);
        invitation.setGuardianRole(GuardianRole.valueOf(request.guardianRole()));
        invitation.setInviteTokenHash(lookupHasher.hash(rawToken));
        invitation.setInvitedAt(now);
        invitation.setExpiresAt(now.plus(INVITE_TTL));
        invitation.setNotifyShifts(request.notifyShifts() == null || request.notifyShifts());

        Guardianship saved = guardianshipRepository.save(invitation);
        auditEventRecorder.record(
                "GUARDIAN_INVITED",
                "CareRecipient",
                careRecipientId,
                saved.getGuardianRole().name());
        return toResponse(saved, rawToken);
    }

    @Override
    @Transactional
    public GuardianshipResponse acceptInvitation(Jwt jwt, String token) {
        String tokenHash = lookupHasher.hash(token.trim());
        Guardianship invitation = guardianshipRepository
                .findByInviteTokenHashAndRevokedAtIsNull(tokenHash)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.GONE, "INVITATION_EXPIRED", "Lời mời giám hộ không tồn tại hoặc đã hết hạn."));

        Instant now = Instant.now(clock);
        if (invitation.getExpiresAt() != null && now.isAfter(invitation.getExpiresAt())) {
            throw new BusinessException(HttpStatus.GONE, "INVITATION_EXPIRED", "Lời mời giám hộ đã quá hạn 7 ngày.");
        }
        Customer accepter = customerService.ensureCustomer(jwt);
        if (guardianshipRepository
                .findByCareRecipientIdAndCustomerIdAndRevokedAtIsNull(invitation.getCareRecipientId(), accepter.getId())
                .isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_GUARDIAN", "Bạn đã có quyền quản lý hồ sơ này.");
        }

        invitation.setCustomerId(accepter.getId());
        invitation.setAcceptedAt(now);
        invitation.setInviteTokenHash(null);
        Guardianship saved = guardianshipRepository.save(invitation);
        auditEventRecorder.record(
                "GUARDIAN_ACCEPTED",
                "CareRecipient",
                saved.getCareRecipientId(),
                saved.getGuardianRole().name());
        return toResponse(saved, null);
    }

    @Override
    @Transactional
    public void revoke(Jwt jwt, UUID careRecipientId, UUID guardianshipId) {
        careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.OWNER);
        Guardianship target = guardianshipRepository
                .findById(guardianshipId)
                .filter(g -> g.getCareRecipientId().equals(careRecipientId) && g.getRevokedAt() == null)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "GUARDIAN_NOT_FOUND", "Không tìm thấy thành viên giám hộ."));

        if (target.getGuardianRole() == GuardianRole.OWNER) {
            long ownerCount = guardianshipRepository.countByCareRecipientIdAndGuardianRoleAndRevokedAtIsNull(
                    careRecipientId, GuardianRole.OWNER);
            if (ownerCount <= 1) {
                throw new BusinessException(
                        HttpStatus.CONFLICT,
                        "LAST_OWNER_CANNOT_BE_REVOKED",
                        "Hồ sơ luôn phải có ít nhất 1 người Quản trị (OWNER) (US-02-006).");
            }
        }
        target.setRevokedAt(Instant.now(clock));
        guardianshipRepository.save(target);
        auditEventRecorder.record(
                "GUARDIAN_REVOKED",
                "CareRecipient",
                careRecipientId,
                target.getGuardianRole().name());
    }

    private GuardianshipResponse toResponse(Guardianship g, String rawToken) {
        String name = g.getCustomerId() == null
                ? null
                : customerRepository
                        .findById(g.getCustomerId())
                        .map(Customer::getFullName)
                        .orElse(null);
        String phoneMasked = g.getInvitedPhone() == null ? null : PiiMasker.maskPhone(g.getInvitedPhone());
        return careRecipientMapper.toGuardianshipResponse(g, name, phoneMasked, rawToken);
    }
}
