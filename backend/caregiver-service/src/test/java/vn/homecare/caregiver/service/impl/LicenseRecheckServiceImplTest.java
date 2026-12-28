package vn.homecare.caregiver.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverType;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.LicenseRecheckRun;
import vn.homecare.caregiver.entity.VerificationDocument;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.LicenseRecheckRunRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;

class LicenseRecheckServiceImplTest {
    private final CaregiverRepository caregivers = mock(CaregiverRepository.class);
    private final VerificationDocumentRepository documents = mock(VerificationDocumentRepository.class);
    private final LicenseRecheckRunRepository runs = mock(LicenseRecheckRunRepository.class);
    private final LicenseRecheckServiceImpl service = new LicenseRecheckServiceImpl(caregivers, documents, runs);

    @Test
    void samplesExactlyTenPercentOncePerQuarter() {
        List<Caregiver> population = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Caregiver caregiver = new Caregiver();
            caregiver.setId(new UUID(0, i + 1));
            caregiver.setStatus(CaregiverStatus.ACTIVE);
            caregiver.setCaregiverType(CaregiverType.NURSE_MEDICAL);
            population.add(caregiver);
            VerificationDocument license = new VerificationDocument();
            license.setStatus(DocumentStatus.VERIFIED);
            license.setExpiresAt(LocalDate.of(2028, 1, 1));
            when(documents.findByCaregiverIdAndDocumentType(caregiver.getId(), DocumentType.PRACTICE_LICENSE))
                    .thenReturn(List.of(license));
        }
        when(caregivers.findAll()).thenReturn(population);
        when(runs.existsByQuarterKey("2026-Q4")).thenReturn(false, true);
        Instant now = Instant.parse("2026-12-28T03:00:00Z");

        service.scheduleQuarterlySample(now);
        service.scheduleQuarterlySample(now);

        ArgumentCaptor<Caregiver> selected = ArgumentCaptor.forClass(Caregiver.class);
        verify(caregivers, times(2)).save(selected.capture());
        assertEquals(2, selected.getAllValues().size());
        selected.getAllValues().forEach(c -> assertNotNull(c.getLicenseRecheckDueAt()));
        ArgumentCaptor<LicenseRecheckRun> run = ArgumentCaptor.forClass(LicenseRecheckRun.class);
        verify(runs).save(run.capture());
        assertEquals("2026-Q4", run.getValue().getQuarterKey());
        assertEquals(20, run.getValue().getPopulationSize());
        assertEquals(2, run.getValue().getSampleSize());
    }
}
