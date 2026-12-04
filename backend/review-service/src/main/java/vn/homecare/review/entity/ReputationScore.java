package vn.homecare.review.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Caregiver reputation score projection and history breakdown (DD-0132, US-12-003). */
@Entity
@Table(name = "reputation_scores")
@Getter
@Setter
@NoArgsConstructor
public class ReputationScore {

    @Id
    @Column(name = "caregiver_id", nullable = false, updatable = false)
    private UUID caregiverId;

    @Column(name = "score", precision = 5, scale = 2, nullable = false)
    private BigDecimal score = new BigDecimal("85.00");

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "components", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> components = new HashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "history", columnDefinition = "jsonb", nullable = false)
    private List<Map<String, Object>> history = new ArrayList<>();

    @Column(name = "below_threshold_warning", nullable = false)
    private boolean belowThresholdWarning;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }
}
