package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Long-term care package with session count and discount (DD-0070, US-04-005). */
@Entity
@Table(name = "service_packages")
@Getter
@Setter
@NoArgsConstructor
public class ServicePackage extends CatalogBaseEntity {

    @Column(name = "code", length = 30, nullable = false, unique = true)
    private String code;

    @Column(name = "name", length = 150, nullable = false)
    private String name;

    @Column(name = "care_service_id", nullable = false)
    private UUID careServiceId;

    @Column(name = "session_count", nullable = false)
    private int sessionCount;

    @Column(name = "hours_per_session", nullable = false)
    private int hoursPerSession = 4;

    @Column(name = "validity_days", nullable = false)
    private int validityDays = 30;

    @Column(name = "discount_bps", nullable = false)
    private int discountBps;

    @Column(name = "payment_cycle", length = 20, nullable = false)
    private String paymentCycle = "PREPAID";

    @Column(name = "refund_policy_note")
    private String refundPolicyNote;

    @Column(name = "visible", nullable = false)
    private boolean visible = true;
}
