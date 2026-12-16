package vn.homecare.dispatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "manual_assignments")
@Getter
@Setter
public class ManualAssignment extends DispatchBaseEntity {
    @Column(name = "dispatch_request_id", nullable = false)
    private UUID dispatchRequestId;

    @Column(name = "dispatcher_id", nullable = false)
    private UUID dispatcherId;

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "reason", nullable = false)
    private String reason;
}
