package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Unit price row by service, level, optional ward, and effective date window (DD-0068, US-04-003). */
@Entity
@Table(name = "service_prices")
@Getter
@Setter
@NoArgsConstructor
public class ServicePrice extends CatalogBaseEntity {

    @Column(name = "care_service_id", nullable = false)
    private UUID careServiceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "price_unit", length = 12, nullable = false)
    private PriceUnit priceUnit;

    @Column(name = "caregiver_level", length = 5, nullable = false)
    private String caregiverLevel = "C1";

    @Column(name = "ward_code", length = 10)
    private String wardCode;

    @Column(name = "price_vnd", nullable = false)
    private long priceVnd;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;
}
