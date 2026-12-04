package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Surcharge rule for night, weekend, holiday, urgent, or two-staff shifts (DD-0069, US-04-003). */
@Entity
@Table(name = "surcharges")
@Getter
@Setter
@NoArgsConstructor
public class Surcharge extends CatalogBaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "surcharge_type", length = 20, nullable = false, unique = true)
    private SurchargeType surchargeType;

    @Column(name = "rate_bps", nullable = false)
    private int rateBps;

    @Column(name = "flat_amount_vnd", nullable = false)
    private long flatAmountVnd;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rule", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> rule = new HashMap<>();

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
