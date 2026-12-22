package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "caregiver_tests")
@Getter
@Setter
public class CaregiverTest extends CaregiverBaseEntity {
    @Column(name = "test_code", nullable = false, length = 80)
    private String testCode;

    @Column(name = "test_version", nullable = false)
    private int testVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "questions", nullable = false, columnDefinition = "jsonb")
    private String questionsJson;

    @Column(name = "passing_score", nullable = false)
    private double passingScore = 80;

    @Column(name = "time_limit_minutes", nullable = false)
    private int timeLimitMinutes = 30;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
