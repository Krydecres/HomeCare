package vn.homecare.customer.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.common.security.PiiMasker;
import vn.homecare.customer.dto.request.CreateCareRecipientRequest;
import vn.homecare.customer.dto.request.UpdateCareRecipientRequest;
import vn.homecare.customer.dto.request.UpdateMatchingPreferencesRequest;
import vn.homecare.customer.dto.response.CareAddressResponse;
import vn.homecare.customer.dto.response.CareContextResponse;
import vn.homecare.customer.dto.response.CareContextResponse.CareContextEmergencyContact;
import vn.homecare.customer.dto.response.CareRecipientResponse;
import vn.homecare.customer.dto.response.CareRecipientSummaryResponse;
import vn.homecare.customer.dto.response.ElderHomeResponse;
import vn.homecare.customer.dto.response.EmergencyContactResponse;
import vn.homecare.customer.dto.response.HealthProfileResponse;
import vn.homecare.customer.dto.response.MatchingPreferencesResponse;
import vn.homecare.customer.entity.CareAddress;
import vn.homecare.customer.entity.CareRecipient;
import vn.homecare.customer.entity.CognitiveStatus;
import vn.homecare.customer.entity.Customer;
import vn.homecare.customer.entity.DependencyLevel;
import vn.homecare.customer.entity.EmergencyContact;
import vn.homecare.customer.entity.Gender;
import vn.homecare.customer.entity.GuardianRole;
import vn.homecare.customer.entity.Guardianship;
import vn.homecare.customer.entity.HealthProfile;
import vn.homecare.customer.entity.MobilityLevel;
import vn.homecare.customer.entity.RecipientConsent;
import vn.homecare.customer.entity.RecipientConsentType;
import vn.homecare.customer.entity.RecipientType;
import vn.homecare.customer.entity.ShiftAccessGrant;
import vn.homecare.customer.event.CareRecipientCreatedEvent;
import vn.homecare.customer.event.CareRecipientUpdatedEvent;
import vn.homecare.customer.mapper.CareAddressMapper;
import vn.homecare.customer.mapper.CareRecipientMapper;
import vn.homecare.customer.repository.CareAddressRepository;
import vn.homecare.customer.repository.CareRecipientRepository;
import vn.homecare.customer.repository.CustomerRepository;
import vn.homecare.customer.repository.EmergencyContactRepository;
import vn.homecare.customer.repository.GuardianshipRepository;
import vn.homecare.customer.repository.HealthProfileRepository;
import vn.homecare.customer.repository.RecipientConsentRepository;
import vn.homecare.customer.repository.ShiftAccessGrantRepository;
import vn.homecare.customer.security.CustomerActorResolver;
import vn.homecare.customer.service.CareRecipientService;
import vn.homecare.customer.service.CustomerService;

@Service
public class CareRecipientServiceImpl implements CareRecipientService {

    private static final int MAX_RECIPIENTS_PER_CUSTOMER = 20;
    private static final Duration SHIFT_ACCESS_BUFFER = Duration.ofHours(24);
    private static final Set<String> FORBIDDEN_DISCRIMINATORY_KEYS =
            Set.of("ethnicity", "religion", "region", "hometown", "danToc", "tonGiao", "vungMien");

    private final CustomerService customerService;
    private final CustomerRepository customerRepository;
    private final CareRecipientRepository careRecipientRepository;
    private final HealthProfileRepository healthProfileRepository;
    private final CareAddressRepository careAddressRepository;
    private final EmergencyContactRepository emergencyContactRepository;
    private final GuardianshipRepository guardianshipRepository;
    private final RecipientConsentRepository recipientConsentRepository;
    private final ShiftAccessGrantRepository shiftAccessGrantRepository;
    private final CareRecipientMapper careRecipientMapper;
    private final CareAddressMapper careAddressMapper;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public CareRecipientServiceImpl(
            CustomerService customerService,
            CustomerRepository customerRepository,
            CareRecipientRepository careRecipientRepository,
            HealthProfileRepository healthProfileRepository,
            CareAddressRepository careAddressRepository,
            EmergencyContactRepository emergencyContactRepository,
            GuardianshipRepository guardianshipRepository,
            RecipientConsentRepository recipientConsentRepository,
            ShiftAccessGrantRepository shiftAccessGrantRepository,
            CareRecipientMapper careRecipientMapper,
            CareAddressMapper careAddressMapper,
            OutboxEventRecorder outboxEventRecorder,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.customerService = customerService;
        this.customerRepository = customerRepository;
        this.careRecipientRepository = careRecipientRepository;
        this.healthProfileRepository = healthProfileRepository;
        this.careAddressRepository = careAddressRepository;
        this.emergencyContactRepository = emergencyContactRepository;
        this.guardianshipRepository = guardianshipRepository;
        this.recipientConsentRepository = recipientConsentRepository;
        this.shiftAccessGrantRepository = shiftAccessGrantRepository;
        this.careRecipientMapper = careRecipientMapper;
        this.careAddressMapper = careAddressMapper;
        this.outboxEventRecorder = outboxEventRecorder;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public List<CareRecipientSummaryResponse> listMyRecipients(Jwt jwt) {
        Set<String> roles = CustomerActorResolver.currentRoles();
        UUID accountId = CustomerActorResolver.accountId(jwt);
        if (roles.contains("ELDER") && !roles.contains("CUSTOMER")) {
            return careRecipientRepository
                    .findFirstByElderAccountIdAndDeletedAtIsNull(accountId)
                    .map(r -> List.of(toSummary(r, "VIEWER")))
                    .orElseGet(List::of);
        }

        Customer customer = customerService.ensureCustomer(jwt);
        Map<UUID, CareRecipientSummaryResponse> result = new LinkedHashMap<>();
        for (CareRecipient owned :
                careRecipientRepository.findByOwnerCustomerIdAndDeletedAtIsNullOrderByCreatedAtAsc(customer.getId())) {
            result.put(owned.getId(), toSummary(owned, GuardianRole.OWNER.name()));
        }
        List<Guardianship> memberships =
                guardianshipRepository.findByCustomerIdAndAcceptedAtIsNotNullAndRevokedAtIsNull(customer.getId());
        for (Guardianship g : memberships) {
            if (!result.containsKey(g.getCareRecipientId())) {
                careRecipientRepository
                        .findByIdAndDeletedAtIsNull(g.getCareRecipientId())
                        .ifPresent(r -> result.put(
                                r.getId(), toSummary(r, g.getGuardianRole().name())));
            }
        }
        return new ArrayList<>(result.values());
    }

    @Override
    @Transactional
    public CareRecipientResponse create(Jwt jwt, CreateCareRecipientRequest request) {
        Customer customer = customerService.ensureCustomer(jwt);
        long existingCount = careRecipientRepository.countByOwnerCustomerIdAndDeletedAtIsNull(customer.getId());
        if (existingCount >= MAX_RECIPIENTS_PER_CUSTOMER) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    "RECIPIENT_LIMIT_REACHED",
                    "Số lượng hồ sơ người được chăm sóc đã đạt giới hạn cho phép.");
        }

        RecipientType type = request.recipientType() == null
                ? RecipientType.ELDERLY
                : RecipientType.valueOf(request.recipientType());
        validateNewbornRules(type, request.dateOfBirth(), Boolean.TRUE.equals(request.livesAlone()));

        CareRecipient recipient = new CareRecipient();
        recipient.setOwnerCustomerId(customer.getId());
        recipient.setFullName(request.fullName().trim());
        recipient.setDateOfBirth(request.dateOfBirth());
        recipient.setGender(Gender.valueOf(request.gender()));
        recipient.setRelationship(request.relationship().trim());
        recipient.setRecipientType(type);
        recipient.setMobilityLevel(MobilityLevel.valueOf(request.mobilityLevel()));
        recipient.setCognitiveStatus(CognitiveStatus.valueOf(request.cognitiveStatus()));
        recipient.setDependencyLevel(
                request.dependencyLevel() == null
                        ? DependencyLevel.PARTIAL
                        : DependencyLevel.valueOf(request.dependencyLevel()));
        recipient.setLivesAlone(Boolean.TRUE.equals(request.livesAlone()));
        recipient.setWeightKg(request.weightKg());
        recipient.setHeightCm(request.heightCm());
        recipient.setPreferredLanguage(request.preferredLanguage());
        recipient.setHobbies(request.hobbies());
        recipient.setAvatarKey(request.avatarKey());
        recipient.setMotherRecipientId(request.motherRecipientId());
        recipient.setNewbornDetails(request.newbornDetails());

        CareRecipient saved = careRecipientRepository.save(recipient);

        Guardianship ownerGuard = new Guardianship();
        ownerGuard.setCareRecipientId(saved.getId());
        ownerGuard.setCustomerId(customer.getId());
        ownerGuard.setGuardianRole(GuardianRole.OWNER);
        ownerGuard.setInvitedAt(Instant.now(clock));
        ownerGuard.setAcceptedAt(Instant.now(clock));
        ownerGuard.setNotifyShifts(true);
        guardianshipRepository.save(ownerGuard);

        Instant now = Instant.now(clock);
        outboxEventRecorder.record(
                "CareRecipient",
                saved.getId(),
                "care-recipient.created",
                new CareRecipientCreatedEvent(
                        saved.getId(),
                        customer.getAccountId(),
                        request.wardCode(),
                        saved.getRecipientType().name(),
                        saved.isLivesAlone(),
                        saved.getDependencyLevel().name(),
                        now));
        auditEventRecorder.record(
                "CARE_RECIPIENT_CREATED",
                "CareRecipient",
                saved.getId(),
                saved.getRecipientType().name());
        return buildDetailResponse(saved, false);
    }

    @Override
    @Transactional
    public CareRecipientResponse getDetail(Jwt jwt, UUID id) {
        CareRecipient recipient = careRecipientRepository
                .findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CARE_RECIPIENT_NOT_FOUND", "Không tìm thấy hồ sơ người được chăm sóc."));

        Set<String> roles = CustomerActorResolver.currentRoles();
        UUID actorAccountId = CustomerActorResolver.accountId(jwt);
        boolean viewedByCaregiver = false;

        if (roles.contains("DISPATCHER") || roles.contains("ADMIN")) {
            auditEventRecorder.record("CARE_RECIPIENT_VIEWED_BY_STAFF", "CareRecipient", recipient.getId(), "support");
        } else if (roles.contains("CUSTOMER") && hasGuardianAccess(jwt, recipient, GuardianRole.VIEWER)) {
            auditEventRecorder.record("CARE_RECIPIENT_VIEWED", "CareRecipient", recipient.getId(), "guardian");
        } else if (roles.contains("ELDER") && actorAccountId.equals(recipient.getElderAccountId())) {
            auditEventRecorder.record("CARE_RECIPIENT_VIEWED_BY_ELDER", "CareRecipient", recipient.getId(), "self");
        } else if (roles.contains("CAREGIVER")) {
            // US-14-005: Caregiver may ONLY view within [startTime - 24h, endTime + 24h] of an assigned shift.
            if (!isWithinCaregiverShiftWindow(recipient.getId(), actorAccountId)) {
                auditEventRecorder.record(
                        "CARE_RECIPIENT_ACCESS_DENIED", "CareRecipient", recipient.getId(), "ACCESS_WINDOW_CLOSED");
                throw new BusinessException(
                        HttpStatus.FORBIDDEN,
                        "ACCESS_WINDOW_CLOSED",
                        "Nhân viên chỉ xem được hồ sơ trong khung 24h trước đến 24h sau ca được giao (US-14-005).");
            }
            viewedByCaregiver = true;
            auditEventRecorder.record(
                    "CARE_RECIPIENT_VIEWED_BY_CAREGIVER", "CareRecipient", recipient.getId(), "shift");
        } else {
            auditEventRecorder.record(
                    "CARE_RECIPIENT_ACCESS_DENIED", "CareRecipient", recipient.getId(), "NO_RELATION");
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "ACCESS_WINDOW_CLOSED", "Bạn không có quyền truy cập hồ sơ này.");
        }

        return buildDetailResponse(recipient, viewedByCaregiver);
    }

    @Override
    @Transactional
    public CareRecipientResponse update(Jwt jwt, UUID id, UpdateCareRecipientRequest request) {
        CareRecipient recipient = requireManagedRecipient(jwt, id, GuardianRole.MANAGER);
        RecipientType type = request.recipientType() == null
                ? recipient.getRecipientType()
                : RecipientType.valueOf(request.recipientType());
        boolean livesAlone = request.livesAlone() != null ? request.livesAlone() : recipient.isLivesAlone();
        validateNewbornRules(type, request.dateOfBirth(), livesAlone);

        recipient.setFullName(request.fullName().trim());
        recipient.setDateOfBirth(request.dateOfBirth());
        recipient.setGender(Gender.valueOf(request.gender()));
        recipient.setRelationship(request.relationship().trim());
        recipient.setRecipientType(type);
        recipient.setMobilityLevel(MobilityLevel.valueOf(request.mobilityLevel()));
        recipient.setCognitiveStatus(CognitiveStatus.valueOf(request.cognitiveStatus()));
        if (request.dependencyLevel() != null) {
            recipient.setDependencyLevel(DependencyLevel.valueOf(request.dependencyLevel()));
        }
        recipient.setLivesAlone(livesAlone);
        recipient.setWeightKg(request.weightKg());
        recipient.setHeightCm(request.heightCm());
        recipient.setPreferredLanguage(request.preferredLanguage());
        recipient.setHobbies(request.hobbies());
        recipient.setAvatarKey(request.avatarKey());
        if (request.elderAccountId() != null) {
            recipient.setElderAccountId(request.elderAccountId());
        }
        recipient.setMotherRecipientId(request.motherRecipientId());
        recipient.setNewbornDetails(request.newbornDetails());
        recipient.setBloodType(request.bloodType());
        recipient.setPreferredHospitalName(request.preferredHospitalName());
        recipient.setPreferredHospitalAddress(request.preferredHospitalAddress());
        if (request.bhytNumber() != null && !request.bhytNumber().isBlank()) {
            recipient.setBhytNumber(request.bhytNumber().trim());
        }

        CareRecipient saved = careRecipientRepository.save(recipient);
        Customer owner = customerRepository.findById(saved.getOwnerCustomerId()).orElseThrow();
        String primaryWard = careAddressRepository
                .findFirstByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(saved.getId())
                .map(CareAddress::getWardCode)
                .orElse(null);

        outboxEventRecorder.record(
                "CareRecipient",
                saved.getId(),
                "care-recipient.updated",
                new CareRecipientUpdatedEvent(
                        saved.getId(),
                        owner.getAccountId(),
                        primaryWard,
                        "PROFILE_UPDATED",
                        saved.isLivesAlone(),
                        saved.getDependencyLevel().name(),
                        Instant.now(clock)));
        auditEventRecorder.record("CARE_RECIPIENT_UPDATED", "CareRecipient", saved.getId(), null);
        return buildDetailResponse(saved, false);
    }

    @Override
    @Transactional
    public MatchingPreferencesResponse updateMatchingPreferences(
            Jwt jwt, UUID id, UpdateMatchingPreferencesRequest request) {
        CareRecipient recipient = requireManagedRecipient(jwt, id, GuardianRole.MANAGER);
        if (request.extraCriteria() != null) {
            for (String key : request.extraCriteria().keySet()) {
                if (FORBIDDEN_DISCRIMINATORY_KEYS.contains(key.trim())) {
                    throw new BusinessException(
                            HttpStatus.UNPROCESSABLE_ENTITY,
                            "DISCRIMINATORY_CRITERIA_FORBIDDEN",
                            "Không cho phép lọc theo vùng miền, dân tộc, tôn giáo (US-02-010).");
                }
            }
        }

        Map<String, Object> prefs = new HashMap<>();
        int requiredCount = 0;
        if (request.caregiverGender() != null) {
            prefs.put("caregiverGender", request.caregiverGender());
            prefs.put("genderPriority", defaultPriority(request.genderPriority()));
            if ("REQUIRED".equals(prefs.get("genderPriority")) && !"ANY".equals(request.caregiverGender())) {
                requiredCount++;
            }
        }
        if (request.preferredLanguage() != null && !request.preferredLanguage().isBlank()) {
            prefs.put("preferredLanguage", request.preferredLanguage().trim());
            prefs.put("languagePriority", defaultPriority(request.languagePriority()));
            if ("REQUIRED".equals(prefs.get("languagePriority"))) {
                requiredCount++;
            }
        }
        if (request.nonSmoking() != null) {
            prefs.put("nonSmoking", request.nonSmoking());
            prefs.put("nonSmokingPriority", defaultPriority(request.nonSmokingPriority()));
            if ("REQUIRED".equals(prefs.get("nonSmokingPriority")) && Boolean.TRUE.equals(request.nonSmoking())) {
                requiredCount++;
            }
        }
        if (request.conditionExperiences() != null
                && !request.conditionExperiences().isEmpty()) {
            prefs.put("conditionExperiences", List.copyOf(request.conditionExperiences()));
            prefs.put("experiencePriority", defaultPriority(request.experiencePriority()));
            if ("REQUIRED".equals(prefs.get("experiencePriority"))) {
                requiredCount++;
            }
        }

        recipient.setMatchingPreferences(prefs);
        careRecipientRepository.save(recipient);
        auditEventRecorder.record("MATCHING_PREFERENCES_UPDATED", "CareRecipient", recipient.getId(), null);

        List<String> warnings = new ArrayList<>();
        if (requiredCount > 0) {
            warnings.add("Tiêu chí 'Bắt buộc' làm thu hẹp danh sách ứng viên và có thể kéo dài thời gian ghép ca.");
        }
        return new MatchingPreferencesResponse(recipient.getId(), prefs, requiredCount, requiredCount > 0, warnings);
    }

    @Override
    @Transactional(readOnly = true)
    public MatchingPreferencesResponse getMatchingPreferences(Jwt jwt, UUID id) {
        CareRecipient recipient = requireManagedRecipient(jwt, id, GuardianRole.VIEWER);
        Map<String, Object> prefs =
                recipient.getMatchingPreferences() == null ? Map.of() : recipient.getMatchingPreferences();
        int reqCount = (int) prefs.values().stream().filter("REQUIRED"::equals).count();
        return new MatchingPreferencesResponse(
                recipient.getId(),
                prefs,
                reqCount,
                reqCount > 0,
                reqCount > 0 ? List.of("Tiêu chí 'Bắt buộc' làm thu hẹp danh sách ứng viên.") : List.of());
    }

    @Override
    @Transactional(readOnly = true)
    public ElderHomeResponse getElderHome(Jwt jwt) {
        UUID elderAccountId = CustomerActorResolver.accountId(jwt);
        CareRecipient recipient = careRecipientRepository
                .findFirstByElderAccountIdAndDeletedAtIsNull(elderAccountId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "CARE_RECIPIENT_NOT_FOUND",
                        "Tài khoản người cao tuổi chưa được liên kết với hồ sơ chăm sóc."));

        Instant now = Instant.now(clock);
        ShiftAccessGrant upcoming =
                shiftAccessGrantRepository
                        .findByCareRecipientIdAndRevokedFalseOrderByStartTimeAsc(recipient.getId())
                        .stream()
                        .filter(g -> g.getEndTime().isAfter(now))
                        .findFirst()
                        .orElse(null);

        List<EmergencyContact> contacts =
                emergencyContactRepository.findByCareRecipientIdOrderByPriorityAsc(recipient.getId());
        String contactName =
                contacts.isEmpty() ? "Người thân" : contacts.getFirst().getFullName();
        String contactPhone = contacts.isEmpty() ? "115" : contacts.getFirst().getPhone();

        return new ElderHomeResponse(
                recipient.getId(),
                recipient.getFullName(),
                upcoming != null ? upcoming.getShiftId() : null,
                upcoming != null && upcoming.getCaregiverName() != null
                        ? upcoming.getCaregiverName()
                        : "Chưa có lịch đến hôm nay",
                upcoming != null ? upcoming.getCaregiverAvatarKey() : null,
                upcoming != null ? upcoming.getStartTime() : null,
                contactName,
                contactPhone,
                "115");
    }

    @Override
    @Transactional(readOnly = true)
    public CareContextResponse getInternalCareContext(UUID id) {
        CareRecipient recipient = careRecipientRepository
                .findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CARE_RECIPIENT_NOT_FOUND", "Không tìm thấy hồ sơ người được chăm sóc."));
        Customer owner =
                customerRepository.findById(recipient.getOwnerCustomerId()).orElseThrow();
        HealthProfile hp = healthProfileRepository.findByCareRecipientId(id).orElse(null);
        CareAddress addr = careAddressRepository
                .findFirstByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(id)
                .orElse(null);
        List<CareContextEmergencyContact> contacts =
                emergencyContactRepository.findByCareRecipientIdOrderByPriorityAsc(id).stream()
                        .map(c -> new CareContextEmergencyContact(
                                c.getFullName(), c.getPhone(), c.getRelationship(), c.getPriority(), c.isHasHouseKey()))
                        .toList();
        boolean careConsent = recipientConsentRepository
                .findFirstByCareRecipientIdAndConsentTypeOrderByGivenAtDesc(id, RecipientConsentType.CARE)
                .map(RecipientConsent::isGranted)
                .orElse(false);

        return new CareContextResponse(
                recipient.getId(),
                recipient.getOwnerCustomerId(),
                owner.getAccountId(),
                recipient.getFullName(),
                recipient.getRecipientType().name(),
                recipient.getMobilityLevel().name(),
                recipient.getCognitiveStatus().name(),
                recipient.getDependencyLevel().name(),
                recipient.isLivesAlone(),
                recipient.requiresTwoCaregiversWarning(),
                careConsent,
                hp != null && hp.isInfectiousPpeRequired(),
                hp != null ? hp.getAllergies() : null,
                hp != null ? hp.getRiskFlags() : List.of(),
                addr != null ? addr.getLocationType().name() : null,
                addr != null ? addr.getWardCode() : null,
                addr != null ? addr.getLatitude() : null,
                addr != null ? addr.getLongitude() : null,
                addr != null && addr.isHasIndoorCamera(),
                addr != null ? addr.getHospitalId() : null,
                addr != null ? addr.getHospitalName() : null,
                addr != null ? addr.getDepartment() : null,
                addr != null ? addr.getRoom() : null,
                addr != null ? addr.getBed() : null,
                recipient.getMatchingPreferences() == null ? Map.of() : recipient.getMatchingPreferences(),
                contacts,
                recipient.getDateOfBirth(),
                recipient.getGender().name(),
                addr != null && addr.isHasPets());
    }

    @Override
    @Transactional
    public CareRecipient requireManagedRecipient(Jwt jwt, UUID recipientId, GuardianRole minRole) {
        CareRecipient recipient = careRecipientRepository
                .findByIdAndDeletedAtIsNull(recipientId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CARE_RECIPIENT_NOT_FOUND", "Không tìm thấy hồ sơ người được chăm sóc."));
        if (!hasGuardianAccess(jwt, recipient, minRole)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    "INSUFFICIENT_GUARDIAN_ROLE",
                    "Chỉ người quản trị hồ sơ mới được thực hiện thao tác này (US-02-006).");
        }
        return recipient;
    }

    private boolean hasGuardianAccess(Jwt jwt, CareRecipient recipient, GuardianRole minRole) {
        Customer customer = customerService.ensureCustomer(jwt);
        if (recipient.getOwnerCustomerId().equals(customer.getId())) {
            return true;
        }
        return guardianshipRepository
                .findByCareRecipientIdAndCustomerIdAndRevokedAtIsNull(recipient.getId(), customer.getId())
                .filter(g -> g.getAcceptedAt() != null)
                .map(g -> roleRank(g.getGuardianRole()) >= roleRank(minRole))
                .orElse(false);
    }

    private static int roleRank(GuardianRole role) {
        return switch (role) {
            case OWNER -> 3;
            case MANAGER -> 2;
            case VIEWER -> 1;
        };
    }

    private boolean isWithinCaregiverShiftWindow(UUID careRecipientId, UUID caregiverAccountId) {
        Instant now = Instant.now(clock);
        return shiftAccessGrantRepository
                .findByCareRecipientIdAndCaregiverAccountIdAndRevokedFalse(careRecipientId, caregiverAccountId)
                .stream()
                .anyMatch(g -> !now.isBefore(g.getStartTime().minus(SHIFT_ACCESS_BUFFER))
                        && !now.isAfter(g.getEndTime().plus(SHIFT_ACCESS_BUFFER)));
    }

    private void validateNewbornRules(RecipientType type, LocalDate dob, boolean livesAlone) {
        if (type == RecipientType.NEWBORN) {
            if (livesAlone) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "NEWBORN_CANNOT_LIVE_ALONE",
                        "Trẻ sơ sinh bắt buộc có người lớn của gia đình ở cùng trong suốt ca (US-02-011).");
            }
            long daysOld = ChronoUnit.DAYS.between(dob, LocalDate.now(clock));
            if (daysOld > 95) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "NEWBORN_AGE_EXCEEDED",
                        "Hồ sơ trẻ sơ sinh chỉ áp dụng cho bé ≤ 3 tháng tuổi (OQ-019, US-02-011).");
            }
        }
    }

    private CareRecipientSummaryResponse toSummary(CareRecipient r, String guardianRole) {
        CareAddress addr = careAddressRepository
                .findFirstByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(r.getId())
                .orElse(null);
        List<EmergencyContact> contacts = emergencyContactRepository.findByCareRecipientIdOrderByPriorityAsc(r.getId());
        int minContacts = r.isLivesAlone() ? 2 : 1;
        boolean hasConsent = recipientConsentRepository
                .findFirstByCareRecipientIdAndConsentTypeOrderByGivenAtDesc(r.getId(), RecipientConsentType.CARE)
                .map(RecipientConsent::isGranted)
                .orElse(false);
        boolean ready = addr != null && addr.isServiceAreaActive() && contacts.size() >= minContacts && hasConsent;
        return careRecipientMapper.toSummary(r, guardianRole, addr != null ? addr.getWardCode() : null, ready);
    }

    private CareRecipientResponse buildDetailResponse(CareRecipient r, boolean viewedByCaregiver) {
        HealthProfileResponse hpResponse = healthProfileRepository
                .findByCareRecipientId(r.getId())
                .map(hp -> {
                    String infectious =
                            viewedByCaregiver && !hp.isInfectiousDiscloseName() ? null : hp.getInfectiousDetail();
                    List<String> docs = hp.getDischargeDocumentKeys() == null
                                    || hp.getDischargeDocumentKeys().isBlank()
                            ? List.of()
                            : List.of(hp.getDischargeDocumentKeys().split(","));
                    return careRecipientMapper.toHealthProfileResponse(hp, infectious, docs);
                })
                .orElse(null);

        List<CareAddressResponse> addresses =
                careAddressRepository.findByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(r.getId()).stream()
                        .map(
                                a -> careAddressMapper.toResponse(
                                        a,
                                        a.isServiceAreaActive()
                                                ? null
                                                : "Địa chỉ nằm ngoài khu vực đang phục vụ; hồ sơ vẫn được lưu nhưng chưa thể đặt lịch."))
                        .toList();

        List<EmergencyContactResponse> contacts =
                emergencyContactRepository.findByCareRecipientIdOrderByPriorityAsc(r.getId()).stream()
                        .map(careAddressMapper::toEmergencyContactResponse)
                        .toList();

        List<String> safetyProtocols = new ArrayList<>();
        if (r.isLivesAlone()) {
            safetyProtocols.add("CHECKIN_SELFIE_REQUIRED");
            safetyProtocols.add("AUTO_REPORT_TO_EMERGENCY_CONTACTS");
            safetyProtocols.add("NOSHOW_15M_EMERGENCY_ALERT");
            safetyProtocols.add("WELFARE_CHECK_ENABLED");
            safetyProtocols.add("MIN_CAREGIVER_LEVEL_C2_VERIFIED");
        }
        if (r.requiresTwoCaregiversWarning()) {
            safetyProtocols.add("SUGGEST_TWO_CAREGIVERS_FOR_TRANSFER");
        }
        if (r.getRecipientType() == RecipientType.NEWBORN) {
            safetyProtocols.add("NEWBORN_VITAL_THRESHOLDS");
            safetyProtocols.add("ADULT_FAMILY_PRESENCE_REQUIRED");
        }

        boolean highDepAlone = r.isLivesAlone() && r.getDependencyLevel() == DependencyLevel.FULL;
        String bhytMasked = r.getBhytNumber() == null ? null : PiiMasker.maskPhone(r.getBhytNumber());

        return careRecipientMapper.toResponse(
                r, bhytMasked, highDepAlone, safetyProtocols, hpResponse, addresses, contacts);
    }

    private static String defaultPriority(String p) {
        return p == null || p.isBlank() ? "PREFERRED" : p;
    }
}
