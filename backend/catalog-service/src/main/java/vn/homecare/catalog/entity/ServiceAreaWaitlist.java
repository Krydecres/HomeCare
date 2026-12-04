package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Customer demand registration for COMING_SOON wards (US-04-004). */
@Entity
@Table(name = "service_area_waitlists")
@Getter
@Setter
@NoArgsConstructor
public class ServiceAreaWaitlist extends CatalogBaseEntity {

    @Column(name = "ward_code", length = 10, nullable = false)
    private String wardCode;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "care_service_code", length = 30)
    private String careServiceCode;

    @Column(name = "note", length = 255)
    private String note;
}
