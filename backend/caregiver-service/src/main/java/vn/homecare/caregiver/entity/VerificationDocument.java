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

@Entity
@Table(name = "verification_documents")
@Getter
@Setter
public class VerificationDocument extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false, length = 40)
    private DocumentType documentType;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "file_key_enc", nullable = false)
    private String fileKey;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "back_file_key_enc")
    private String backFileKey;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "doc_number_enc")
    private String documentNumber;

    @Column(name = "issued_at")
    private LocalDate issuedAt;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    @Column(name = "issuing_authority", length = 160)
    private String issuingAuthority;

    @Column(name = "scope_service_codes", columnDefinition = "text")
    private String scopeServiceCodes;

    @Column(name = "degree_school", length = 160)
    private String degreeSchool;

    @Column(name = "degree_major", length = 160)
    private String degreeMajor;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private DocumentStatus status = DocumentStatus.PENDING;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reject_reason")
    private String rejectReason;
}
