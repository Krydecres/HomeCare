package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

@Entity
@Table(name = "work_histories")
@Getter
@Setter
public class WorkHistory extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "organization", nullable = false, length = 200)
    private String organization;

    @Column(name = "department", length = 160)
    private String department;

    @Column(name = "position", length = 120)
    private String position;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date")
    private LocalDate toDate;

    @Column(name = "verified", nullable = false, length = 24)
    private String verified = "SELF_REPORTED";

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "document_key_enc")
    private String documentKey;

    @Column(name = "reference_one_name", length = 160)
    private String referenceOneName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "reference_one_phone_enc")
    private String referenceOnePhone;

    @Column(name = "reference_one_title", length = 120)
    private String referenceOneTitle;

    @Column(name = "reference_one_relation", length = 120)
    private String referenceOneRelation;

    @Column(name = "reference_two_name", length = 160)
    private String referenceTwoName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "reference_two_phone_enc")
    private String referenceTwoPhone;

    @Column(name = "reference_two_title", length = 120)
    private String referenceTwoTitle;

    @Column(name = "reference_two_relation", length = 120)
    private String referenceTwoRelation;

    @Column(name = "evidence_type", length = 40)
    private String evidenceType;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "reference_review_enc", columnDefinition = "text")
    private String referenceReview;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;
}
