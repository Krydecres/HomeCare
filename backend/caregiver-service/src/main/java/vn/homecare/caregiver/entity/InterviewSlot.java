package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import vn.homecare.common.security.EncryptedStringConverter;

@Entity
@Table(name = "interview_slots")
@Getter
@Setter
public class InterviewSlot extends CaregiverBaseEntity {
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(name = "interviewer_id", nullable = false)
    private UUID interviewerId;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "meeting_url_enc")
    private String meetingUrl;

    @Column(name = "status", nullable = false, length = 24)
    private String status = "OPEN";
}
