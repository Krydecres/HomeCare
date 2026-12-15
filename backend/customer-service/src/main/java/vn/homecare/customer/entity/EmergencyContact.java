package vn.homecare.customer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

/** Prioritized emergency contact (DD-0038, US-02-004). */
@Entity
@Table(name = "emergency_contacts")
@Getter
@Setter
@NoArgsConstructor
public class EmergencyContact extends CustomerBaseEntity {

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Column(name = "full_name", length = 100, nullable = false)
    private String fullName;

    @Column(name = "relationship", length = 30, nullable = false)
    private String relationship;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "phone_enc", nullable = false)
    private String phone;

    @Column(name = "province_code", length = 10)
    private String provinceCode;

    @Column(name = "priority", nullable = false)
    private short priority;

    @Column(name = "has_house_key", nullable = false)
    private boolean hasHouseKey;
}
