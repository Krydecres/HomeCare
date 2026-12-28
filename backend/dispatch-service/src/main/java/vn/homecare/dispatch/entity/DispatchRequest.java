package vn.homecare.dispatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "dispatch_requests")
@Getter
@Setter
public class DispatchRequest extends DispatchBaseEntity {
    @Column(name = "shift_id", nullable = false, unique = true)
    private UUID shiftId;

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private DispatchStatus status = DispatchStatus.SEARCHING;

    @Column(name = "radius_km", nullable = false)
    private int radiusKm = 10;

    @Column(name = "attempt", nullable = false)
    private int attempt;

    @Column(name = "search_tier", nullable = false)
    private int searchTier = 1;

    @Column(name = "urgent", nullable = false)
    private boolean urgent;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(name = "search_deadline_at", nullable = false)
    private Instant searchDeadlineAt;

    @Column(name = "next_search_at", nullable = false)
    private Instant nextSearchAt;

    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    @Column(name = "service_code", nullable = false, length = 80)
    private String serviceCode;

    @Column(name = "required_skills", columnDefinition = "text[]", nullable = false)
    private String[] requiredSkills = new String[0];

    @Column(name = "requires_medical_license", nullable = false)
    private boolean requiresMedicalLicense;

    @Column(name = "customer_accepts_new_caregivers", nullable = false)
    private boolean customerAcceptsNewCaregivers;

    @Column(name = "lives_alone", nullable = false)
    private boolean livesAlone;

    @Column(name = "high_dependency", nullable = false)
    private boolean highDependency;

    @Column(name = "blocked_caregiver_ids", columnDefinition = "uuid[]", nullable = false)
    private UUID[] blockedCaregiverIds = new UUID[0];

    @Column(name = "latitude", nullable = false)
    private double latitude;

    @Column(name = "longitude", nullable = false)
    private double longitude;

    @Column(name = "partner_org_id")
    private UUID partnerOrgId;

    @Column(name = "selected_caregiver_id")
    private UUID selectedCaregiverId;

    @Column(name = "replacement_requested", nullable = false)
    private boolean replacementRequested;

    @Column(name = "replacement_caregiver_id")
    private UUID replacementCaregiverId;

    @Column(name = "ward_code", length = 10)
    private String wardCode;
}
