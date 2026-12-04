package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Shared skill dictionary (DD-0076, US-04-001). */
@Entity
@Table(name = "skill_definitions")
@Getter
@Setter
@NoArgsConstructor
public class SkillDefinition {

    @Id
    @Column(name = "skill_code", length = 40, nullable = false, updatable = false)
    private String skillCode;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Column(name = "requires_medical", nullable = false)
    private boolean requiresMedical;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public SkillDefinition(String skillCode, String name, boolean requiresMedical) {
        this.skillCode = skillCode;
        this.name = name;
        this.requiresMedical = requiresMedical;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
