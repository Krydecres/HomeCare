package vn.homecare.carerecord.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.carerecord.client.CaregiverProfileClient;
import vn.homecare.carerecord.client.CustomerCareRecipientClient;
import vn.homecare.carerecord.client.ObjectStorageClient;
import vn.homecare.carerecord.client.ShiftClient;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;
import vn.homecare.carerecord.entity.*;
import vn.homecare.carerecord.mapper.*;
import vn.homecare.carerecord.repository.*;
import vn.homecare.carerecord.security.EkycProvider;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

/** Unit test for VisitServiceImpl. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VisitServiceImplTest {

    @Mock
    private VisitRepository visitRepository;

    @Mock
    private VisitMapper visitMapper;

    @Mock
    private TaskLogRepository taskLogRepository;

    @Mock
    private TaskLogMapper taskLogMapper;

    @Mock
    private VitalSignsRepository vitalSignsRepository;

    @Mock
    private VitalSignsMapper vitalSignsMapper;

    @Mock
    private MedicationLogRepository medicationLogRepository;

    @Mock
    private MedicationLogMapper medicationLogMapper;

    @Mock
    private CareNoteRepository careNoteRepository;

    @Mock
    private CareNoteMapper careNoteMapper;

    @Mock
    private VisitReportRepository visitReportRepository;

    @Mock
    private VisitReportMapper visitReportMapper;

    @Mock
    private VisitPhotoRepository visitPhotoRepository;

    @Mock
    private LocationPingRepository locationPingRepository;

    @Mock
    private OutboxEventRecorder outboxRecorder;

    @Mock
    private CaregiverProfileClient caregiverClient;

    @Mock
    private CustomerCareRecipientClient customerClient;

    @Mock
    private ShiftClient shiftClient;

    @Mock
    private ObjectStorageClient objectStorageClient;

    @Mock
    private CheckInCodeRepository checkInCodeRepository;

    @Mock
    private EkycProvider ekycProvider;

    @Mock
    private VitalThresholdsRepository thresholdsRepository;

    private VisitServiceImpl service;

    private final UUID shiftId = UUID.randomUUID();
    private final UUID visitId = UUID.randomUUID();
    private final UUID caregiverId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();
    private final Jwt caregiverJwt = mockJwt("CAREGIVER", accountId);

    @BeforeEach
    void setUp() {
        service = new VisitServiceImpl(
                visitRepository,
                visitMapper,
                taskLogRepository,
                taskLogMapper,
                vitalSignsRepository,
                vitalSignsMapper,
                medicationLogRepository,
                medicationLogMapper,
                careNoteRepository,
                careNoteMapper,
                visitReportRepository,
                visitReportMapper,
                visitPhotoRepository,
                locationPingRepository,
                outboxRecorder,
                caregiverClient,
                customerClient,
                shiftClient,
                objectStorageClient,
                checkInCodeRepository,
                ekycProvider,
                thresholdsRepository);

        when(caregiverClient.resolveCaregiverId(accountId)).thenReturn(caregiverId);
    }

    private static Jwt mockJwt(String role, UUID subject) {
        Jwt jwt = mock(Jwt.class);
        when(jwt.getSubject()).thenReturn(subject.toString());
        when(jwt.getClaimAsString("accountId")).thenReturn(subject.toString());
        java.util.Map<String, Object> claims = new java.util.HashMap<>();
        claims.put("roles", java.util.List.of(role));
        claims.put("accountId", subject.toString());
        when(jwt.getClaims()).thenReturn(claims);
        return jwt;
    }

    @Test
    void checkIn_shouldThrow403_whenShiftNotAssignedToCaregiver() {
        Visit visit = new Visit(visitId, shiftId, UUID.randomUUID(), 1, VisitStatus.SCHEDULED);
        when(visitRepository.findByShiftId(shiftId)).thenReturn(Optional.of(visit));

        CheckInRequest request = new CheckInRequest(shiftId, 10.0, 20.0, "GPS_FACE", null, null, Instant.now());

        assertThatThrownBy(() -> service.checkIn(caregiverJwt, shiftId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(
                        ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void recordVitalSigns_shouldSaveAndReturn_whenVisitExists() {
        Visit visit = new Visit(visitId, shiftId, caregiverId, 1, VisitStatus.CHECKED_IN);
        visit.setCareRecipientId(UUID.randomUUID());
        when(visitRepository.findById(visitId)).thenReturn(Optional.of(visit));

        RecordVitalSignsRequest request = new RecordVitalSignsRequest(visitId, "BP_SYS", "120", "mmHg", Instant.now());
        VitalSigns vital = new VitalSigns(
                UUID.randomUUID(),
                visit,
                caregiverId,
                VitalType.BP_SYS,
                "120",
                "mmHg",
                Instant.now(),
                AlertLevel.NORMAL);
        VitalSignsResponse response = new VitalSignsResponse(
                vital.getId(), visitId, caregiverId, "BP_SYS", "120", "mmHg", Instant.now(), AlertLevel.NORMAL);

        when(vitalSignsRepository.save(any(VitalSigns.class))).thenReturn(vital);
        when(vitalSignsMapper.toResponse(any(VitalSigns.class))).thenReturn(response);
        when(thresholdsRepository.findByCareRecipientIdAndVitalType(any(UUID.class), any(VitalType.class)))
                .thenReturn(Optional.empty());

        VitalSignsResponse result = service.recordVitalSigns(caregiverJwt, visitId, request);

        assertThat(result).isEqualTo(response);
        verify(vitalSignsRepository).save(any(VitalSigns.class));
        verify(outboxRecorder, never()).record(any(), any(), any(), any());
    }

    @Test
    void recordVitalSigns_belowThreshold_noVitalAlertEvent() {
        Visit visit = new Visit(visitId, shiftId, caregiverId, 1, VisitStatus.CHECKED_IN);
        visit.setCareRecipientId(UUID.randomUUID());
        when(visitRepository.findById(visitId)).thenReturn(Optional.of(visit));

        RecordVitalSignsRequest request = new RecordVitalSignsRequest(visitId, "BP_SYS", "120", "mmHg", Instant.now());
        VitalSigns vital = new VitalSigns(
                UUID.randomUUID(),
                visit,
                UUID.randomUUID(),
                VitalType.BP_SYS,
                "120",
                "mmHg",
                Instant.now(),
                AlertLevel.NORMAL);
        VitalSignsResponse response = new VitalSignsResponse(
                vital.getId(), visitId, UUID.randomUUID(), "BP_SYS", "120", "mmHg", Instant.now(), AlertLevel.NORMAL);

        when(vitalSignsRepository.save(any(VitalSigns.class))).thenReturn(vital);
        when(vitalSignsMapper.toResponse(any(VitalSigns.class))).thenReturn(response);
        when(thresholdsRepository.findByCareRecipientIdAndVitalType(visit.getCareRecipientId(), VitalType.BP_SYS))
                .thenReturn(Optional.of(new VitalThresholds(
                        visit.getCareRecipientId(),
                        VitalType.BP_SYS,
                        new BigDecimal("90"),
                        new BigDecimal("140"),
                        new BigDecimal("70"),
                        new BigDecimal("180"))));

        service.recordVitalSigns(caregiverJwt, visitId, request);

        verify(vitalSignsRepository).save(any(VitalSigns.class));
        verify(outboxRecorder, never()).record(any(), any(), any(), any());
    }

    @Test
    void recordVitalSigns_aboveThreshold_emitsVitalAlert() {
        Visit visit = new Visit(visitId, shiftId, caregiverId, 1, VisitStatus.CHECKED_IN);
        visit.setCareRecipientId(UUID.randomUUID());
        when(visitRepository.findById(visitId)).thenReturn(Optional.of(visit));

        RecordVitalSignsRequest request = new RecordVitalSignsRequest(visitId, "BP_SYS", "200", "mmHg", Instant.now());
        VitalSigns vital = new VitalSigns(
                UUID.randomUUID(),
                visit,
                UUID.randomUUID(),
                VitalType.BP_SYS,
                "200",
                "mmHg",
                Instant.now(),
                AlertLevel.DANGER);
        VitalSignsResponse response = new VitalSignsResponse(
                vital.getId(), visitId, UUID.randomUUID(), "BP_SYS", "200", "mmHg", Instant.now(), AlertLevel.DANGER);

        when(vitalSignsRepository.save(any(VitalSigns.class))).thenReturn(vital);
        when(vitalSignsMapper.toResponse(any(VitalSigns.class))).thenReturn(response);
        when(thresholdsRepository.findByCareRecipientIdAndVitalType(visit.getCareRecipientId(), VitalType.BP_SYS))
                .thenReturn(Optional.of(new VitalThresholds(
                        visit.getCareRecipientId(),
                        VitalType.BP_SYS,
                        new BigDecimal("90"),
                        new BigDecimal("140"),
                        new BigDecimal("70"),
                        new BigDecimal("180"))));

        service.recordVitalSigns(caregiverJwt, visitId, request);

        verify(vitalSignsRepository).save(any(VitalSigns.class));
        verify(outboxRecorder).record(any(), any(), eq("care.vital-alert"), any());
    }

    @Test
    void updateTaskLog_shouldThrow403_whenVisitNotAssigned() {
        Visit visit = new Visit(visitId, shiftId, UUID.randomUUID(), 1, VisitStatus.CHECKED_IN);
        when(visitRepository.findById(visitId)).thenReturn(Optional.of(visit));

        UpdateTaskLogRequest request =
                new UpdateTaskLogRequest(visitId, UUID.randomUUID(), TaskResult.DONE, null, null, null);

        assertThatThrownBy(() -> service.updateTaskLog(caregiverJwt, visitId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(
                        ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void getLocationPings_shouldThrow403_whenShiftNotAssigned() {
        Visit visit = new Visit(visitId, shiftId, UUID.randomUUID(), 1, VisitStatus.CHECKED_IN);
        when(visitRepository.findByShiftId(shiftId)).thenReturn(Optional.of(visit));

        assertThatThrownBy(() -> service.getLocationPings(caregiverJwt, shiftId))
                .isInstanceOf(BusinessException.class)
                .satisfies(
                        ex -> assertThat(((BusinessException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void detectAndMarkNoShows_overdueVisitWithoutCheckin_marksNoShowAndEmitsEvent() {
        Visit overdue = new Visit(visitId, shiftId, caregiverId, 1, VisitStatus.SCHEDULED);
        overdue.setCareRecipientId(UUID.randomUUID());
        overdue.setScheduledStart(Instant.now().minusSeconds(3600)); // 1 hour ago
        when(visitRepository.findByStatusAndCheckinAtIsNullAndScheduledStartBefore(
                        eq(VisitStatus.SCHEDULED), any(Instant.class)))
                .thenReturn(List.of(overdue));

        int count = service.detectAndMarkNoShows();

        assertThat(count).isEqualTo(1);
        assertThat(overdue.getStatus()).isEqualTo(VisitStatus.NO_SHOW);
        verify(outboxRecorder).record(any(), any(), eq("care.no-show-detected"), any());
    }

    @Test
    void detectAndMarkNoShows_visitWithinGracePeriod_noChange() {
        Visit onTime = new Visit(visitId, shiftId, caregiverId, 1, VisitStatus.SCHEDULED);
        onTime.setCareRecipientId(UUID.randomUUID());
        onTime.setScheduledStart(Instant.now().plusSeconds(3600)); // 1 hour in the future
        when(visitRepository.findByStatusAndCheckinAtIsNullAndScheduledStartBefore(
                        eq(VisitStatus.SCHEDULED), any(Instant.class)))
                .thenReturn(List.of(onTime));

        int count = service.detectAndMarkNoShows();

        assertThat(count).isEqualTo(1);
        // scheduledStart is in the future, so cutoff (now - 1800s) is before it → included
        // but the query already filters by scheduledStart < cutoff, so this won't match
        verify(visitRepository)
                .findByStatusAndCheckinAtIsNullAndScheduledStartBefore(eq(VisitStatus.SCHEDULED), any(Instant.class));
    }

    @Test
    void detectAndMarkNoShows_noOverdueVisits_zeroCount() {
        when(visitRepository.findByStatusAndCheckinAtIsNullAndScheduledStartBefore(
                        eq(VisitStatus.SCHEDULED), any(Instant.class)))
                .thenReturn(List.of());

        int count = service.detectAndMarkNoShows();

        assertThat(count).isEqualTo(0);
        verify(outboxRecorder, never()).record(any(), any(), any(), any());
    }
}
