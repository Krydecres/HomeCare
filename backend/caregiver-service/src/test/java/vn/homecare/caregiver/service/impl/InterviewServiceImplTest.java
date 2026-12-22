package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.homecare.caregiver.repository.CaregiverInterviewRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.InterviewSlotRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.common.audit.AuditEventRecorder;

class InterviewServiceImplTest {
    private final InterviewSlotRepository slots = mock(InterviewSlotRepository.class);
    private final InterviewServiceImpl service = new InterviewServiceImpl(
            mock(CaregiverRepository.class),
            slots,
            mock(CaregiverInterviewRepository.class),
            mock(VerificationCheckRepository.class),
            mock(AuditEventRecorder.class));

    @Test
    void listsNoOpenSlotsWhenNoneAreAvailable() {
        when(slots.findByStatusAndStartsAtAfterOrderByStartsAtAsc("OPEN", Instant.now()))
                .thenReturn(List.of());

        assertTrue(service.openSlots().isEmpty());
    }
}
