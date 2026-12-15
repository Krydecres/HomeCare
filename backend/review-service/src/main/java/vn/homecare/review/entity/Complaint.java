package vn.homecare.review.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.homecare.common.security.EncryptedStringConverter;

/** Customer/caregiver complaint or off-platform deal report (DD-0130, US-12-004, US-12-007). */
@Entity
@Table(name = "complaints")
@Getter
@Setter
@NoArgsConstructor
public class Complaint extends ReviewBaseEntity {

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "complainant_account_id", nullable = false)
    private UUID complainantAccountId;

    @Column(name = "target_caregiver_id")
    private UUID targetCaregiverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", length = 30, nullable = false)
    private ComplaintCategory category;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "description_enc", nullable = false)
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence_keys", columnDefinition = "jsonb", nullable = false)
    private List<String> evidenceKeys = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private ComplaintStatus status = ComplaintStatus.OPEN;

    @Column(name = "priority", length = 10, nullable = false)
    private String priority = "NORMAL";

    @Column(name = "sla_due_at", nullable = false)
    private Instant slaDueAt;

    @Column(name = "caregiver_response_due_at")
    private Instant caregiverResponseDueAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "responses", columnDefinition = "jsonb", nullable = false)
    private List<Map<String, Object>> responses = new ArrayList<>();

    @Column(name = "off_platform_strike_number")
    private Short offPlatformStrikeNumber;

    @Column(name = "reward_voucher_eligible", nullable = false)
    private boolean rewardVoucherEligible;

    @Column(name = "assignee_id")
    private UUID assigneeId;
}
