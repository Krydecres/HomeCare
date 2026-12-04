package vn.homecare.customer.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.customer.dto.request.UpdateHealthProfileRequest;
import vn.homecare.customer.dto.response.HealthProfileResponse;
import vn.homecare.customer.entity.CareAddress;
import vn.homecare.customer.entity.CareRecipient;
import vn.homecare.customer.entity.Customer;
import vn.homecare.customer.entity.GuardianRole;
import vn.homecare.customer.entity.HealthProfile;
import vn.homecare.customer.event.CareRecipientUpdatedEvent;
import vn.homecare.customer.mapper.CareRecipientMapper;
import vn.homecare.customer.repository.CareAddressRepository;
import vn.homecare.customer.repository.CustomerRepository;
import vn.homecare.customer.repository.HealthProfileRepository;
import vn.homecare.customer.security.CustomerActorResolver;
import vn.homecare.customer.service.CareRecipientService;
import vn.homecare.customer.service.HealthProfileService;

@Service
public class HealthProfileServiceImpl implements HealthProfileService {

    private final CareRecipientService careRecipientService;
    private final HealthProfileRepository healthProfileRepository;
    private final CustomerRepository customerRepository;
    private final CareAddressRepository careAddressRepository;
    private final CareRecipientMapper careRecipientMapper;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public HealthProfileServiceImpl(
            CareRecipientService careRecipientService,
            HealthProfileRepository healthProfileRepository,
            CustomerRepository customerRepository,
            CareAddressRepository careAddressRepository,
            CareRecipientMapper careRecipientMapper,
            OutboxEventRecorder outboxEventRecorder,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.careRecipientService = careRecipientService;
        this.healthProfileRepository = healthProfileRepository;
        this.customerRepository = customerRepository;
        this.careAddressRepository = careAddressRepository;
        this.careRecipientMapper = careRecipientMapper;
        this.outboxEventRecorder = outboxEventRecorder;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public HealthProfileResponse getProfile(Jwt jwt, UUID careRecipientId) {
        // Delegates to CareRecipientService.getDetail to enforce US-14-005 time-window + audit rules!
        return careRecipientService.getDetail(jwt, careRecipientId).healthProfile();
    }

    @Override
    @Transactional
    public HealthProfileResponse updateProfile(Jwt jwt, UUID careRecipientId, UpdateHealthProfileRequest request) {
        // US-02-006: ONLY OWNER (Quản trị) may modify the sensitive health profile.
        CareRecipient recipient =
                careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.OWNER);
        UUID actorAccountId = CustomerActorResolver.accountId(jwt);

        HealthProfile profile = healthProfileRepository
                .findByCareRecipientId(careRecipientId)
                .map(existing -> {
                    existing.setProfileVersion(existing.getProfileVersion() + 1);
                    return existing;
                })
                .orElseGet(() -> {
                    HealthProfile hp = new HealthProfile();
                    hp.setCareRecipientId(careRecipientId);
                    hp.setProfileVersion(1);
                    return hp;
                });

        profile.setConditions(request.conditions());
        profile.setAllergies(request.allergies());
        profile.setMedications(request.medications());
        profile.setMobilityNotes(request.mobilityNotes());
        profile.setMedicalDevices(request.medicalDevices() == null ? List.of() : List.copyOf(request.medicalDevices()));
        profile.setRiskFlags(request.riskFlags() == null ? List.of() : List.copyOf(request.riskFlags()));
        profile.setInfectiousPpeRequired(Boolean.TRUE.equals(request.infectiousPpeRequired()));
        profile.setInfectiousDiscloseName(Boolean.TRUE.equals(request.infectiousDiscloseName()));
        profile.setInfectiousDetail(request.infectiousDetail());
        profile.setFamilyWishes(request.familyWishes());
        profile.setDischargeDocumentKeys(
                request.dischargeDocumentKeys() == null
                                || request.dischargeDocumentKeys().isEmpty()
                        ? null
                        : String.join(",", request.dischargeDocumentKeys()));
        profile.setUpdatedByAccountId(actorAccountId);

        HealthProfile saved = healthProfileRepository.save(profile);
        Customer owner =
                customerRepository.findById(recipient.getOwnerCustomerId()).orElseThrow();
        String wardCode = careAddressRepository
                .findFirstByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(careRecipientId)
                .map(CareAddress::getWardCode)
                .orElse(null);

        outboxEventRecorder.record(
                "CareRecipient",
                careRecipientId,
                "care-recipient.updated",
                new CareRecipientUpdatedEvent(
                        careRecipientId,
                        owner.getAccountId(),
                        wardCode,
                        "HEALTH_PROFILE_UPDATED",
                        recipient.isLivesAlone(),
                        recipient.getDependencyLevel().name(),
                        Instant.now(clock)));
        auditEventRecorder.record(
                "HEALTH_PROFILE_UPDATED", "CareRecipient", careRecipientId, "v" + saved.getProfileVersion());

        List<String> docs = saved.getDischargeDocumentKeys() == null
                ? List.of()
                : List.of(saved.getDischargeDocumentKeys().split(","));
        return careRecipientMapper.toHealthProfileResponse(saved, saved.getInfectiousDetail(), docs);
    }
}
