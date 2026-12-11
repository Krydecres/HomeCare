package vn.homecare.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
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

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "issued_by_enc")
    private String issuedBy;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    protected Prescription() {}

    public Prescription(UUID id, UUID bookingId, String fileKey, String issuedBy, LocalDate validUntil) {
        super(id);
        this.bookingId = bookingId;
        this.fileKey = fileKey;
        this.issuedBy = issuedBy;
        this.validUntil = validUntil;
    }
}
