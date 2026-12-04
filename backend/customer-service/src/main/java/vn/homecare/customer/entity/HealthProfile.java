package vn.homecare.customer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.homecare.common.security.EncryptedStringConverter;

/** Encrypted baseline health profile (DD-0032 → DD-0034, US-02-002, R-17). */
@Entity
@Table(name = "health_profiles")
@Getter
@Setter
@NoArgsConstructor
public class HealthProfile extends CustomerBaseEntity {

    @Column(name = "care_recipient_id", nullable = false, unique = true)
    private UUID careRecipientId;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "conditions_enc")
    private String conditions;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "allergies_enc")
    private String allergies;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "medications_enc")
    private String medications;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "mobility_notes_enc")
    private String mobilityNotes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "medical_devices", columnDefinition = "jsonb", nullable = false)
    private List<String> medicalDevices = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "risk_flags", columnDefinition = "jsonb", nullable = false)
    private List<String> riskFlags = new ArrayList<>();

    @Column(name = "infectious_ppe_required", nullable = false)
    private boolean infectiousPpeRequired;

    @Column(name = "infectious_disclose_name", nullable = false)
    private boolean infectiousDiscloseName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "infectious_detail_enc")
    private String infectiousDetail;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "family_wishes_enc")
    private String familyWishes;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "discharge_document_keys_enc")
    private String dischargeDocumentKeys;

    @Column(name = "updated_by_account_id")
    private UUID updatedByAccountId;

    @Column(name = "profile_version", nullable = false)
    private int profileVersion = 1;
}
