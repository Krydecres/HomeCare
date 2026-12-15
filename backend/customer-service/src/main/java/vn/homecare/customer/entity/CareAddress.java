package vn.homecare.customer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

/** Care address: private home or hospital ward/room/bed (DD-0035 → DD-0037, US-02-003, US-02-012). */
@Entity
@Table(name = "care_addresses")
@Getter
@Setter
@NoArgsConstructor
public class CareAddress extends CustomerBaseEntity {

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Enumerated(EnumType.STRING)
    @Column(name = "location_type", length = 20, nullable = false)
    private LocationType locationType = LocationType.HOME;

    @Column(name = "province_code", length = 10)
    private String provinceCode;

    @Column(name = "province_name", length = 100)
    private String provinceName;

    @Column(name = "ward_code", length = 10, nullable = false)
    private String wardCode;

    @Column(name = "ward_name", length = 100)
    private String wardName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "address_line_enc")
    private String addressLine;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "entrance_notes")
    private String entranceNotes;

    @Column(name = "has_pets", nullable = false)
    private boolean hasPets;

    @Column(name = "has_indoor_camera", nullable = false)
    private boolean hasIndoorCamera;

    @Column(name = "has_cohabitants", nullable = false)
    private boolean hasCohabitants = true;

    @Column(name = "hospital_id")
    private UUID hospitalId;

    @Column(name = "hospital_name", length = 150)
    private String hospitalName;

    @Column(name = "department", length = 100)
    private String department;

    @Column(name = "floor", length = 20)
    private String floor;

    @Column(name = "room", length = 20)
    private String room;

    @Column(name = "bed", length = 20)
    private String bed;

    @Column(name = "access_notes")
    private String accessNotes;

    @Column(name = "requires_ward_registration", nullable = false)
    private boolean requiresWardRegistration;

    @Column(name = "service_area_active", nullable = false)
    private boolean serviceAreaActive = true;

    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress;
}
