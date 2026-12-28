package vn.homecare.caregiver.service.impl;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverStatus;
import vn.homecare.caregiver.entity.CaregiverType;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.LicenseRecheckRun;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.LicenseRecheckRunRepository;
import vn.homecare.caregiver.repository.VerificationDocumentRepository;
import vn.homecare.caregiver.service.LicenseRecheckService;

@Service
public class LicenseRecheckServiceImpl implements LicenseRecheckService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final CaregiverRepository caregivers;
    private final VerificationDocumentRepository documents;
    private final LicenseRecheckRunRepository runs;

    public LicenseRecheckServiceImpl(
            CaregiverRepository caregivers,
            VerificationDocumentRepository documents,
            LicenseRecheckRunRepository runs) {
        this.caregivers = caregivers;
        this.documents = documents;
        this.runs = runs;
    }

    @Override
    @Transactional
    public void scheduleQuarterlySample() {
        scheduleQuarterlySample(Instant.now());
    }

    void scheduleQuarterlySample(Instant now) {
        LocalDate today = now.atZone(ZONE).toLocalDate();
        String quarter = today.getYear() + "-Q" + ((today.getMonthValue() - 1) / 3 + 1);
        if (runs.existsByQuarterKey(quarter)) return;
        List<Caregiver> eligible = caregivers.findAll().stream()
                .filter(c ->
                        c.getStatus() == CaregiverStatus.ACTIVE && c.getCaregiverType() == CaregiverType.NURSE_MEDICAL)
                .filter(c ->
                        documents.findByCaregiverIdAndDocumentType(c.getId(), DocumentType.PRACTICE_LICENSE).stream()
                                .anyMatch(d -> d.getStatus() == DocumentStatus.VERIFIED
                                        && d.getExpiresAt() != null
                                        && !d.getExpiresAt().isBefore(today)))
                .sorted(Comparator.comparing(
                        c -> UUID.nameUUIDFromBytes((quarter + ":" + c.getId()).getBytes(StandardCharsets.UTF_8))
                                .toString()))
                .toList();
        int sampleSize = (eligible.size() + 9) / 10;
        for (Caregiver caregiver : eligible.subList(0, sampleSize)) {
            caregiver.setLicenseRecheckDueAt(now);
            caregivers.save(caregiver);
        }
        LicenseRecheckRun run = new LicenseRecheckRun();
        run.setQuarterKey(quarter);
        run.setPopulationSize(eligible.size());
        run.setSampleSize(sampleSize);
        run.setRunAt(now);
        runs.save(run);
    }
}
