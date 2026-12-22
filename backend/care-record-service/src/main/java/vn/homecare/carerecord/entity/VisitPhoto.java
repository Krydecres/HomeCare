package vn.homecare.carerecord.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import vn.homecare.common.security.EncryptedStringConverter;

/** Ảnh trong ca (DD-0105). */
@Entity
@Table(name = "visit_photos", schema = "care_record")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VisitPhoto {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "visit_id", nullable = false)
    private Visit visit;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "file_key_enc", nullable = false)
    private String fileKeyEnc;

    @Column(name = "photo_kind", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private PhotoKind photoKind;

    @Column(name = "consent_ref", nullable = false)
    private UUID consentRef;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public VisitPhoto(UUID id, Visit visit, String fileKeyEnc, PhotoKind photoKind, UUID consentRef) {
        this.id = id;
        this.visit = visit;
        this.fileKeyEnc = fileKeyEnc;
        this.photoKind = photoKind;
        this.consentRef = consentRef;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Visit getVisit() {
        return visit;
    }

    public void setVisit(Visit visit) {
        this.visit = visit;
    }

    public String getFileKeyEnc() {
        return fileKeyEnc;
    }

    public void setFileKeyEnc(String fileKeyEnc) {
        this.fileKeyEnc = fileKeyEnc;
    }

    public PhotoKind getPhotoKind() {
        return photoKind;
    }

    public void setPhotoKind(PhotoKind photoKind) {
        this.photoKind = photoKind;
    }

    public UUID getConsentRef() {
        return consentRef;
    }

    public void setConsentRef(UUID consentRef) {
        this.consentRef = consentRef;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }
}
