package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Promo code or compensation voucher (DD-0075, US-04-007). */
@Entity
@Table(name = "promotions")
@Getter
@Setter
@NoArgsConstructor
public class Promotion extends CatalogBaseEntity {

    @Column(name = "code", length = 30, nullable = false, unique = true)
    private String code;

    @Column(name = "name", length = 150, nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", length = 10, nullable = false)
    private DiscountType discountType;

    @Column(name = "discount_value", nullable = false)
    private long discountValue;

    @Column(name = "max_discount_vnd")
    private Long maxDiscountVnd;

    @Column(name = "min_order_vnd", nullable = false)
    private long minOrderVnd;

    @Column(name = "max_uses", nullable = false)
    private int maxUses = 100;

    @Column(name = "used_count", nullable = false)
    private int usedCount;

    @Column(name = "one_per_account", nullable = false)
    private boolean onePerAccount = true;

    @Column(name = "compensation_voucher", nullable = false)
    private boolean compensationVoucher;

    @Column(name = "target_account_id")
    private UUID targetAccountId;

    @Column(name = "valid_from", nullable = false)
    private Instant validFrom;

    @Column(name = "valid_to", nullable = false)
    private Instant validTo;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
