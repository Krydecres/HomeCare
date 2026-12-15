package vn.homecare.customer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Customer favorite or blocked caregiver preference (DD-0042, US-02-009). */
@Entity
@Table(name = "caregiver_preferences")
@Getter
@Setter
@NoArgsConstructor
public class CaregiverPreference extends CustomerBaseEntity {

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "care_recipient_id")
    private UUID careRecipientId;

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "preference", length = 10, nullable = false)
    private CaregiverPreferenceType preference;

    @Column(name = "reason", length = 255)
    private String reason;
}
