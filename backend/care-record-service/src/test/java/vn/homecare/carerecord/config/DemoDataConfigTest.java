package vn.homecare.carerecord.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;
import vn.homecare.carerecord.entity.CarePlan;
import vn.homecare.carerecord.entity.CarePlanId;
import vn.homecare.carerecord.entity.CareTask;
import vn.homecare.carerecord.entity.TaskLog;
import vn.homecare.carerecord.entity.Visit;
import vn.homecare.carerecord.entity.VisitStatus;
import vn.homecare.carerecord.entity.VitalSigns;
import vn.homecare.carerecord.repository.CarePlanRepository;
import vn.homecare.carerecord.repository.CareTaskRepository;
import vn.homecare.carerecord.repository.TaskLogRepository;
import vn.homecare.carerecord.repository.VisitRepository;
import vn.homecare.carerecord.repository.VitalSignsRepository;

class DemoDataConfigTest {

    @Test
    @DisplayName(
            "US-15-009: care-record DemoDataConfig only activates on demo profile and aligns with booking/customer")
    void seedsAlignedDemoVisitUnderDemoProfileOnly() {
        Profile profile = DemoDataConfig.class.getAnnotation(Profile.class);
        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("demo");

        CarePlanRepository carePlanRepository = mock(CarePlanRepository.class);
        CareTaskRepository careTaskRepository = mock(CareTaskRepository.class);
        VisitRepository visitRepository = mock(VisitRepository.class);
        VitalSignsRepository vitalSignsRepository = mock(VitalSignsRepository.class);
        TaskLogRepository taskLogRepository = mock(TaskLogRepository.class);

        when(visitRepository.findByShiftId(DemoDataConfig.SHIFT_ID)).thenReturn(Optional.empty());
        when(carePlanRepository.findById(new CarePlanId(DemoDataConfig.CARE_RECIPIENT_ID, 1)))
                .thenReturn(Optional.empty());
        when(careTaskRepository.findById(DemoDataConfig.CARE_TASK_ID)).thenReturn(Optional.empty());
        when(taskLogRepository.findById(DemoDataConfig.TASK_LOG_ID)).thenReturn(Optional.empty());
        when(vitalSignsRepository.findById(DemoDataConfig.VITAL_SIGN_ID)).thenReturn(Optional.empty());

        DemoDataConfig config = new DemoDataConfig(
                carePlanRepository, careTaskRepository, visitRepository, vitalSignsRepository, taskLogRepository);
        config.run();

        ArgumentCaptor<Visit> visitCaptor = ArgumentCaptor.forClass(Visit.class);
        verify(visitRepository).save(visitCaptor.capture());
        Visit savedVisit = visitCaptor.getValue();
        assertThat(savedVisit.getShiftId().toString()).isEqualTo("77770000-0000-7000-8000-000000000004");
        assertThat(savedVisit.getCaregiverId().toString()).isEqualTo("44440000-0000-7000-8000-000000000001");
        assertThat(savedVisit.getStatus()).isEqualTo(VisitStatus.CHECKED_IN);

        verify(carePlanRepository).save(any(CarePlan.class));
        verify(careTaskRepository).save(any(CareTask.class));
        verify(taskLogRepository).save(any(TaskLog.class));
        verify(vitalSignsRepository).save(any(VitalSigns.class));
    }

    @Test
    @DisplayName("US-15-009: care-record DemoDataConfig skips seeding when demo shift already exists")
    void skipsWhenAlreadySeeded() {
        CarePlanRepository carePlanRepository = mock(CarePlanRepository.class);
        CareTaskRepository careTaskRepository = mock(CareTaskRepository.class);
        VisitRepository visitRepository = mock(VisitRepository.class);
        VitalSignsRepository vitalSignsRepository = mock(VitalSignsRepository.class);
        TaskLogRepository taskLogRepository = mock(TaskLogRepository.class);

        when(visitRepository.findByShiftId(DemoDataConfig.SHIFT_ID)).thenReturn(Optional.of(mock(Visit.class)));

        DemoDataConfig config = new DemoDataConfig(
                carePlanRepository, careTaskRepository, visitRepository, vitalSignsRepository, taskLogRepository);
        config.run();

        verify(visitRepository, never()).save(any());
        verify(carePlanRepository, never()).save(any());
    }
}
