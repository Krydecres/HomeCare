package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "caregiver_skills")
@Getter
@Setter
public class CaregiverSkill {
    @jakarta.persistence.Id
    private UUID id;

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "skill_code", nullable = false, length = 80)
    private String skillCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 24)
    private SkillSource source = SkillSource.SELF_REPORTED;
}
