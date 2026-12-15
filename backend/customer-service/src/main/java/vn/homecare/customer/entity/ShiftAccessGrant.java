package vn.homecare.customer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Cached shift assignment window from {@code dispatch.assigned} for US-14-005 time-bounded access control. */
@Entity
@Table(name = "shift_access_grants")
@Getter
@Setter
@NoArgsConstructor
public class ShiftAccessGrant extends CustomerBaseEntity {

    @Column(name = "shift_id", nullable = false, unique = true)
    private UUID shiftId;

    @Column(name = "care_recipient_id", nullable = false)
    private UUID careRecipientId;

    @Column(name = "caregiver_account_id", nullable = false)
    private UUID caregiverAccountId;

    @Column(name = "caregiver_name", length = 100)
    private String caregiverName;

    @Column(name = "caregiver_avatar_key")
    private String caregiverAvatarKey;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "revoked", nullable = false)
    private boolean revoked;
}
