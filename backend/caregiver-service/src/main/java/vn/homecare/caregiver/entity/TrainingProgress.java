package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "caregiver_training")
@Getter
@Setter
public class TrainingProgress extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "course_code", nullable = false, length = 80)
    private String courseCode;

    @Column(name = "course_version", nullable = false)
    private int courseVersion;

    @Column(name = "completed_lesson_ids", columnDefinition = "text[]", nullable = false)
    private String[] completedLessonIds = new String[0];

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "lesson_scores", nullable = false, columnDefinition = "jsonb")
    private String lessonScoresJson = "{}";

    @Column(name = "completed_at")
    private Instant completedAt;
}
