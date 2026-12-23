package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "caregiver_interviews")
@Getter
@Setter
public class CaregiverInterview extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "slot_id", nullable = false, unique = true)
    private UUID slotId;

    @Column(name = "status", nullable = false, length = 24)
    private String status = "BOOKED";

    @Column(name = "communication_score")
    private Integer communicationScore;

    @Column(name = "ethics_score")
    private Integer ethicsScore;

    @Column(name = "scenario_score")
    private Integer scenarioScore;

    @Column(name = "professional_skill_score")
    private Integer professionalSkillScore;

    @Column(name = "outcome", length = 16)
    private String outcome;

    @Column(name = "note")
    private String note;

    @Column(name = "decided_by")
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;
}
