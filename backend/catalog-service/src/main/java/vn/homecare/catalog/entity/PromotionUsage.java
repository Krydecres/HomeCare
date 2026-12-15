package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Tracks per-account promo redemptions (US-04-007). */
@Entity
@Table(name = "promotion_usages")
@Getter
@Setter
@NoArgsConstructor
public class PromotionUsage extends CatalogBaseEntity {

    @Column(name = "promotion_id", nullable = false)
    private UUID promotionId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "used_at", nullable = false)
    private Instant usedAt;
}
