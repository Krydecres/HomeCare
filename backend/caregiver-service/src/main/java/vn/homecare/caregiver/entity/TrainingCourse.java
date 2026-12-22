package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "training_courses")
@Getter
@Setter
public class TrainingCourse extends CaregiverBaseEntity {
    @Column(name = "course_code", nullable = false, length = 80)
    private String courseCode;

    @Column(name = "course_version", nullable = false)
    private int courseVersion;

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "lessons", nullable = false, columnDefinition = "jsonb")
    private String lessonsJson;

    @Column(name = "changed_lesson_ids", columnDefinition = "text[]", nullable = false)
    private String[] changedLessonIds = new String[0];

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
