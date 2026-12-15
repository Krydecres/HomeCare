package vn.homecare.customer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.homecare.common.security.EncryptedStringConverter;

/** Care recipient profile: elderly, patient, newborn, or postpartum mother (DD-0027 → DD-0031, DD-0141 → DD-0143). */
@Entity
@Table(name = "care_recipients")
@Getter
@Setter
@NoArgsConstructor
public class CareRecipient extends CustomerBaseEntity {

    @Column(name = "owner_customer_id", nullable = false)
    private UUID ownerCustomerId;

    @Column(name = "full_name", length = 100, nullable = false)
    private String fullName;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 10, nullable = false)
    private Gender gender;

    @Column(name = "relationship", length = 30, nullable = false)
    private String relationship;

    @Enumerated(EnumType.STRING)
    @Column(name = "recipient_type", length = 20, nullable = false)
    private RecipientType recipientType = RecipientType.ELDERLY;

    @Enumerated(EnumType.STRING)
    @Column(name = "mobility_level", length = 20, nullable = false)
    private MobilityLevel mobilityLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "cognitive_status", length = 20, nullable = false)
    private CognitiveStatus cognitiveStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "dependency_level", length = 20, nullable = false)
    private DependencyLevel dependencyLevel = DependencyLevel.PARTIAL;

    @Column(name = "lives_alone", nullable = false)
    private boolean livesAlone;

    @Column(name = "weight_kg", precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "height_cm")
    private Short heightCm;

    @Column(name = "preferred_language", length = 50)
    private String preferredLanguage;

    @Column(name = "hobbies")
    private String hobbies;

    @Column(name = "avatar_key")
    private String avatarKey;

    @Column(name = "elder_account_id")
    private UUID elderAccountId;

    @Column(name = "mother_recipient_id")
    private UUID motherRecipientId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "newborn_details", columnDefinition = "jsonb")
    private Map<String, Object> newbornDetails;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "matching_preferences", columnDefinition = "jsonb")
    private Map<String, Object> matchingPreferences = new HashMap<>();

    @Column(name = "blood_type", length = 10)
    private String bloodType;

    @Column(name = "preferred_hospital_name", length = 150)
    private String preferredHospitalName;

    @Column(name = "preferred_hospital_address", length = 255)
    private String preferredHospitalAddress;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "bhyt_number_enc")
    private String bhytNumber;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public boolean requiresTwoCaregiversWarning() {
        return mobilityLevel == MobilityLevel.BEDRIDDEN
                && weightKg != null
                && weightKg.compareTo(BigDecimal.valueOf(80)) > 0;
    }
}
