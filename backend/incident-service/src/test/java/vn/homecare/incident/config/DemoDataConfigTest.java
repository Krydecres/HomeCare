package vn.homecare.incident.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;
import vn.homecare.incident.entity.Incident;
import vn.homecare.incident.entity.IncidentAction;
import vn.homecare.incident.repository.IncidentActionRepository;
import vn.homecare.incident.repository.IncidentRepository;

class DemoDataConfigTest {

    @Test
    @DisplayName("US-15-009: incident DemoDataConfig only activates on demo profile and aligns with identity/booking")
    void seedsAlignedDemoIncidentsUnderDemoProfileOnly() {
        Profile profile = DemoDataConfig.class.getAnnotation(Profile.class);
        assertThat(profile).isNotNull();
        assertThat(profile.value()).containsExactly("demo");

        IncidentRepository incidentRepository = mock(IncidentRepository.class);
        IncidentActionRepository actionRepository = mock(IncidentActionRepository.class);
        when(incidentRepository.findById(DemoDataConfig.INCIDENT_ID)).thenReturn(Optional.empty());
        when(incidentRepository.findById(DemoDataConfig.INCIDENT_2_ID)).thenReturn(Optional.empty());
        when(actionRepository.findById(DemoDataConfig.INCIDENT_ACTION_ID)).thenReturn(Optional.empty());

        new DemoDataConfig(incidentRepository, actionRepository).run();

        ArgumentCaptor<Incident> incidentCaptor = ArgumentCaptor.forClass(Incident.class);
        verify(incidentRepository, times(2)).save(incidentCaptor.capture());
        List<Incident> saved = incidentCaptor.getAllValues();

        assertThat(saved.get(0).getReporterAccountId().toString()).isEqualTo("11110000-0000-7000-8000-000000000004");
        assertThat(saved.get(0).getShiftId().toString()).isEqualTo("77770000-0000-7000-8000-000000000004");
        assertThat(saved.get(0).getCareRecipientId().toString()).isEqualTo("22220000-0000-7000-8000-000000000001");
        assertThat(saved.get(0).getLocation()).contains("109.219");

        assertThat(saved.get(1).getReporterAccountId().toString()).isEqualTo("11110000-0000-7000-8000-000000000001");
        assertThat(saved.get(1).getShiftId().toString()).isEqualTo("77770000-0000-7000-8000-000000000003");
        assertThat(saved.get(1).getCareRecipientId().toString()).isEqualTo("22220000-0000-7000-8000-000000000002");
        assertThat(saved.get(1).isAtHospital()).isTrue();

        ArgumentCaptor<IncidentAction> actionCaptor = ArgumentCaptor.forClass(IncidentAction.class);
        verify(actionRepository).save(actionCaptor.capture());
        assertThat(actionCaptor.getValue().getActorAccountId().toString())
                .isEqualTo("11110000-0000-7000-8000-000000000005");
        verify(incidentRepository, times(2)).save(any(Incident.class));
    }
}
