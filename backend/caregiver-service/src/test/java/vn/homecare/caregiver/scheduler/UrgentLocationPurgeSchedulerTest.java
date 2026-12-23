package vn.homecare.caregiver.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.homecare.caregiver.service.AvailabilityService;

class UrgentLocationPurgeSchedulerTest {
    @Test
    void purgeExpiredLocationsUses24HourCutoffAndDoesNotPurgeEarly() {
        AvailabilityService availabilityService = mock(AvailabilityService.class);
        UrgentLocationPurgeScheduler scheduler = new UrgentLocationPurgeScheduler(availabilityService);

        Instant before = Instant.now().minus(Duration.ofHours(24));
        scheduler.purgeExpiredLocations();
        Instant after = Instant.now().minus(Duration.ofHours(24));

        ArgumentCaptor<Instant> cutoffCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(availabilityService).purgeExpiredUrgentLocations(cutoffCaptor.capture());
        assertThat(cutoffCaptor.getValue()).isBetween(before.minusSeconds(1), after.plusSeconds(1));
    }
}
