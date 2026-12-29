package vn.homecare.dispatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Assignment preference for one recurring booking (DD-0236, US-06-009). */
@Entity
@Table(name = "dispatch_preferences")
@Getter
@Setter
public class DispatchPreference extends DispatchBaseEntity {
    @Column(name = "booking_id", nullable = false, unique = true)
    private UUID bookingId;

    @Column(name = "primary_caregiver_id")
    private UUID primaryCaregiverId;

    @Column(name = "backup_caregiver_id")
    private UUID backupCaregiverId;

    @Column(name = "backup_account_id")
    private UUID backupAccountId;

    @Column(name = "recurrence_id")
    private UUID recurrenceId;

    @Column(name = "customer_account_id")
    private UUID customerAccountId;

    @Column(name = "accept_backup_caregiver", nullable = false)
    private boolean acceptBackupCaregiver;
}
