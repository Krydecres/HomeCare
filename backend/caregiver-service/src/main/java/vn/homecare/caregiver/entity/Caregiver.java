package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

/** Caregiver profile and lifecycle state (DD-0043..DD-0047). */
@Entity
@Table(name = "caregivers")
@Getter
@Setter
public class Caregiver extends CaregiverBaseEntity {
    @Column(name = "account_id", nullable = false, unique = true)
    private UUID accountId;

    @Column(name = "full_name", nullable = false, length = 160)
    private String fullName;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "gender", length = 20)
    private String gender;

    @Column(name = "portrait_key")
    private String portraitKey;

    @Column(name = "languages", columnDefinition = "text[]", nullable = false)
    private String[] languages = new String[0];

    @Enumerated(EnumType.STRING)
    @Column(name = "caregiver_type", nullable = false, length = 30)
    private CaregiverType caregiverType = CaregiverType.CAREGIVER;

    @Column(name = "title", length = 100)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private CaregiverStatus status = CaregiverStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "level", nullable = false, length = 10)
    private CaregiverLevel level = CaregiverLevel.C1;

    @Column(name = "rating_avg", nullable = false)
    private double ratingAverage;

    @Column(name = "review_count", nullable = false)
    private int reviewCount;

    @Column(name = "completed_shift_count", nullable = false)
    private int completedShiftCount;

    @Column(name = "confirmed_complaint_count", nullable = false)
    private int confirmedComplaintCount;

    @Column(name = "reputation_score", nullable = false)
    private int reputationScore = 100;

    @Column(name = "cancellation_blocked_until")
    private Instant cancellationBlockedUntil;

    @Column(name = "partner_org_id")
    private UUID partnerOrgId;

    @Column(name = "probation", nullable = false)
    private boolean probation = true;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "cccd_enc")
    private String identityNumber;

    @Column(name = "cccd_hash", unique = true, length = 64)
    private String identityNumberHash;

    @Column(name = "suspected_license_fraud", nullable = false)
    private boolean suspectedLicenseFraud;

    @Column(name = "license_recheck_due_at")
    private Instant licenseRecheckDueAt;

    @Column(name = "gender_pronouns", length = 40)
    private String genderPronouns;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "updated_by")
    private UUID updatedBy;

    public void updateProfile(String name, LocalDate dob, String genderValue, String titleValue, String portrait) {
        fullName = name;
        dateOfBirth = dob;
        gender = genderValue;
        title = titleValue;
        portraitKey = portrait;
    }

    public void changeStatus(CaregiverStatus next) {
        status = next;
    }
}
