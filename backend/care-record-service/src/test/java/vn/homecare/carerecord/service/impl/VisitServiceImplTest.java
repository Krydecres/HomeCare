package vn.homecare.carerecord.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;
import vn.homecare.carerecord.entity.*;
import vn.homecare.carerecord.mapper.*;
import vn.homecare.carerecord.repository.*;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;

/** Unit test for VisitServiceImpl. */
@ExtendWith(MockitoExtension.class)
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

    private VisitServiceImpl service;

    private final UUID shiftId = UUID.randomUUID();
    private final UUID visitId = UUID.randomUUID();
    private final UUID caregiverId = UUID.randomUUID();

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
                outboxRecorder);
    }

    @Test
    void checkIn_shouldThrow_whenShiftNotFound() {
        when(visitRepository.findByShiftId(shiftId)).thenReturn(Optional.empty());

        CheckInRequest request = new CheckInRequest(shiftId, 10.0, 20.0, "GPS_FACE", null, null, Instant.now());

        assertThatThrownBy(() -> service.checkIn(shiftId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex ->
                        assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("SHIFT_NOT_ASSIGNED_TO_YOU"));
    }

    @Test
    void recordVitalSigns_shouldSaveAndReturn_whenVisitExists() {
        Visit visit = new Visit(visitId, shiftId, caregiverId, 1, VisitStatus.CHECKED_IN);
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

        VitalSignsResponse result = service.recordVitalSigns(visitId, request);

        assertThat(result).isEqualTo(response);
        verify(vitalSignsRepository).save(any(VitalSigns.class));
        verify(outboxRecorder).record(any(), any(), any(), any());
    }

    @Test
    void updateTaskLog_shouldThrow_whenVisitNotFound() {
        when(visitRepository.findById(visitId)).thenReturn(Optional.empty());

        UpdateTaskLogRequest request =
                new UpdateTaskLogRequest(visitId, UUID.randomUUID(), TaskResult.DONE, null, null, null);

        assertThatThrownBy(() -> service.updateTaskLog(visitId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex ->
                        assertThat(((BusinessException) ex).getErrorCode()).isEqualTo("VISIT_NOT_FOUND"));
    }

    @Test
    void getLocationPings_shouldReturnEmptyList_whenNoPings() {
        when(locationPingRepository.findByShiftIdOrderByRecordedAtDesc(shiftId)).thenReturn(List.of());

        List<LocationPingResponse> result = service.getLocationPings(shiftId);

        assertThat(result).isEmpty();
    }
}
