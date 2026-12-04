package vn.homecare.customer.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.customer.dto.request.CreateCareRecipientRequest;
import vn.homecare.customer.dto.request.UpdateMatchingPreferencesRequest;
import vn.homecare.customer.entity.CareRecipient;
import vn.homecare.customer.entity.CognitiveStatus;
import vn.homecare.customer.entity.Customer;
import vn.homecare.customer.entity.DependencyLevel;
import vn.homecare.customer.entity.Gender;
import vn.homecare.customer.entity.MobilityLevel;
import vn.homecare.customer.entity.RecipientType;
import vn.homecare.customer.entity.ShiftAccessGrant;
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
import vn.homecare.customer.service.CustomerService;

@ExtendWith(MockitoExtension.class)
class CareRecipientServiceImplTest {

    @Mock
    CustomerService customerService;

    @Mock
    CustomerRepository customerRepository;

    @Mock
    CareRecipientRepository careRecipientRepository;

    @Mock
    HealthProfileRepository healthProfileRepository;

    @Mock
    CareAddressRepository careAddressRepository;

    @Mock
    EmergencyContactRepository emergencyContactRepository;

    @Mock
    GuardianshipRepository guardianshipRepository;

    @Mock
    RecipientConsentRepository recipientConsentRepository;

    @Mock
    ShiftAccessGrantRepository shiftAccessGrantRepository;

    @Mock
    CareRecipientMapper careRecipientMapper;

    @Mock
    CareAddressMapper careAddressMapper;

    @Mock
    OutboxEventRecorder outboxEventRecorder;

    @Mock
    AuditEventRecorder auditEventRecorder;

    CareRecipientServiceImpl service;

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-03T08:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        service = new CareRecipientServiceImpl(
                customerService,
                customerRepository,
                careRecipientRepository,
                healthProfileRepository,
                careAddressRepository,
                emergencyContactRepository,
                guardianshipRepository,
                recipientConsentRepository,
                shiftAccessGrantRepository,
                careRecipientMapper,
                careAddressMapper,
                outboxEventRecorder,
                auditEventRecorder,
                clock);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private static Jwt buildJwt(UUID accountId, String role) {
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject(accountId.toString())
                .claim("accountId", accountId.toString())
                .build();
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        return jwt;
    }

    @Test
    @DisplayName("TC-US-02-011-1: trẻ sơ sinh không được đánh dấu sống một mình → NEWBORN_CANNOT_LIVE_ALONE")
    void rejectsNewbornLivingAlone() {
        UUID accountId = UUID.randomUUID();
        Jwt jwt = buildJwt(accountId, "CUSTOMER");
        Customer customer = new Customer();
        customer.setAccountId(accountId);
        when(customerService.ensureCustomer(jwt)).thenReturn(customer);
        when(careRecipientRepository.countByOwnerCustomerIdAndDeletedAtIsNull(any()))
                .thenReturn(0L);

        CreateCareRecipientRequest req = new CreateCareRecipientRequest(
                "Bé An",
                LocalDate.of(2026, 11, 15),
                "FEMALE",
                "CON",
                "NEWBORN",
                "BEDRIDDEN",
                "ALERT",
                "FULL",
                true,
                BigDecimal.valueOf(3.4),
                (short) 50,
                null,
                null,
                null,
                null,
                null,
                "GL-QNN");

        assertThatThrownBy(() -> service.create(jwt, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("NEWBORN_CANNOT_LIVE_ALONE");
    }

    @Test
    @DisplayName("TC-US-02-010-1: lọc tiêu chí vùng miền/dân tộc/tôn giáo bị từ chối chống phân biệt đối xử")
    void rejectsDiscriminatoryMatchingCriteria() {
        UUID accountId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        Jwt jwt = buildJwt(accountId, "CUSTOMER");

        Customer customer = new Customer() {
            {
                setAccountId(accountId);
            }

            @Override
            public UUID getId() {
                return customerId;
            }
        };
        CareRecipient recipient = new CareRecipient();
        recipient.setOwnerCustomerId(customerId);

        when(customerService.ensureCustomer(jwt)).thenReturn(customer);
        when(careRecipientRepository.findByIdAndDeletedAtIsNull(recipientId)).thenReturn(Optional.of(recipient));

        UpdateMatchingPreferencesRequest req = new UpdateMatchingPreferencesRequest(
                "FEMALE",
                "REQUIRED",
                "Tiếng Việt",
                "PREFERRED",
                true,
                "PREFERRED",
                List.of(),
                "PREFERRED",
                Map.of("religion", "ANY"));

        assertThatThrownBy(() -> service.updateMatchingPreferences(jwt, recipientId, req))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("DISCRIMINATORY_CRITERIA_FORBIDDEN");
    }

    @Test
    @DisplayName("TC-US-14-005-1: nhân viên truy cập hồ sơ ngoài cửa sổ 24h trước/sau ca → 403 ACCESS_WINDOW_CLOSED")
    void blocksCaregiverOutsideShiftWindow() {
        UUID caregiverAccountId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        Jwt jwt = buildJwt(caregiverAccountId, "CAREGIVER");

        CareRecipient recipient = new CareRecipient();
        recipient.setOwnerCustomerId(UUID.randomUUID());
        recipient.setGender(Gender.FEMALE);
        recipient.setRecipientType(RecipientType.ELDERLY);
        recipient.setMobilityLevel(MobilityLevel.BEDRIDDEN);
        recipient.setCognitiveStatus(CognitiveStatus.ALERT);
        recipient.setDependencyLevel(DependencyLevel.FULL);
        recipient.setWeightKg(BigDecimal.valueOf(85));
        assertThat(recipient.requiresTwoCaregiversWarning()).isTrue();

        ShiftAccessGrant expiredGrant = new ShiftAccessGrant();
        expiredGrant.setCareRecipientId(recipientId);
        expiredGrant.setCaregiverAccountId(caregiverAccountId);
        // Shift ended 48h ago → outside 24h post-shift buffer
        expiredGrant.setStartTime(Instant.parse("2026-11-30T01:00:00Z"));
        expiredGrant.setEndTime(Instant.parse("2026-11-30T05:00:00Z"));

        when(careRecipientRepository.findByIdAndDeletedAtIsNull(recipientId)).thenReturn(Optional.of(recipient));
        when(shiftAccessGrantRepository.findByCareRecipientIdAndCaregiverAccountIdAndRevokedFalse(any(), any()))
                .thenReturn(List.of(expiredGrant));

        assertThatThrownBy(() -> service.getDetail(jwt, recipientId))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo("ACCESS_WINDOW_CLOSED");
    }
}
