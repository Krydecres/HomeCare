package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

@Entity
@Table(name = "partner_organizations")
@Getter
@Setter
public class PartnerOrganization extends CaregiverBaseEntity {
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "tax_code", nullable = false, unique = true, length = 40)
    private String taxCode;

    @Column(name = "license_number", length = 80)
    private String licenseNumber;

    @Column(name = "license_expires_at")
    private LocalDate licenseExpiresAt;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "license_file_key_enc")
    private String licenseFileKey;

    @Column(name = "address", nullable = false)
    private String address;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private PartnerOrgStatus status = PartnerOrgStatus.PENDING_VERIFICATION;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "bank_account_enc")
    private String bankAccount;

    @Column(name = "contact_name", length = 160)
    private String contactName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "contact_phone_enc")
    private String contactPhone;
}
