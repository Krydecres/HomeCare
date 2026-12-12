package vn.homecare.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import vn.homecare.common.security.EncryptedStringConverter;

/** Medical order / prescription uploaded for medical services (DD-0088, US-05-015). */
@Entity
@Table(name = "prescriptions")
@Getter
public class Prescription extends BaseEntity {

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "file_key_enc", nullable = false)
    private String fileKey;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "issued_by_enc")
    private String issuedBy;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "facility_name_enc")
    private String facilityName;

    @Column(name = "issued_date")
    private LocalDate issuedDate;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "summary_enc")
    private String summary;

    @Column(name = "verified_by_caregiver_at")
    private Instant verifiedByCaregiverAt;

    @Column(name = "verified_by")
    private UUID verifiedBy;

    protected Prescription() {}

    public Prescription(UUID id, UUID bookingId, String fileKey, String issuedBy, LocalDate validUntil) {
        this(id, bookingId, fileKey, null, issuedBy, null, null, validUntil, null);
    }

    public Prescription(
            UUID id,
            UUID bookingId,
            String fileKey,
            String contentType,
            String issuedBy,
            String facilityName,
            LocalDate issuedDate,
            LocalDate validUntil,
            String summary) {
        super(id);
        this.bookingId = bookingId;
        this.fileKey = fileKey;
        this.contentType = contentType;
        this.issuedBy = issuedBy;
        this.facilityName = facilityName;
        this.issuedDate = issuedDate;
        this.validUntil = validUntil;
        this.summary = summary;
    }

    public void markVerifiedByCaregiver(UUID caregiverId, Instant verifiedAt) {
        this.verifiedBy = caregiverId;
        this.verifiedByCaregiverAt = verifiedAt;
    }
}
