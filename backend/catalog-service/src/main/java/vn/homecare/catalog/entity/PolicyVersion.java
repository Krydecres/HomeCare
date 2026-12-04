package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Immutable versioned platform policy and operational parameters (DD-0073, DD-0074, US-04-006, US-13-006). */
@Entity
@Table(name = "policy_versions")
@Getter
@Setter
@NoArgsConstructor
public class PolicyVersion extends CatalogBaseEntity {

    @Column(name = "policy_version", nullable = false, unique = true)
    private int policyVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "cancel_rules", columnDefinition = "jsonb", nullable = false)
    private Map<String, Integer> cancelRules = new HashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "commission_bps_by_level", columnDefinition = "jsonb", nullable = false)
    private Map<String, Integer> commissionBpsByLevel = new HashMap<>();

    @Column(name = "default_hospital_share_bps", nullable = false)
    private int defaultHospitalShareBps = 500;

    @Column(name = "platform_fee_vnd", nullable = false)
    private long platformFeeVnd = 10_000L;

    @Column(name = "no_show_fee_vnd", nullable = false)
    private long noShowFeeVnd = 100_000L;

    @Column(name = "payout_hold_hours", nullable = false)
    private int payoutHoldHours = 24;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "operational_params", columnDefinition = "jsonb", nullable = false)
    private Map<String, Integer> operationalParams = new HashMap<>();

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 10, nullable = false)
    private PolicyStatus status = PolicyStatus.ACTIVE;

    @Column(name = "created_by", length = 64)
    private String createdBy;

    @Column(name = "change_note")
    private String changeNote;
}
