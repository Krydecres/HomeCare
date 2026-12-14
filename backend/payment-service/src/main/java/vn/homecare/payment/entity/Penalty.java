package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;

/** Penalty or compensation entry recorded against a shift cancellation or no-show (DD-0122, US-10-012). */
@Entity
@Table(name = "penalties")
@Getter
public class Penalty extends BaseEntity {

    @Column(name = "subject_type", nullable = false, length = 15)
    private String subjectType;

    @Column(name = "subject_id", nullable = false)
    private UUID subjectId;

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "amount_vnd", nullable = false)
    private long amountVnd;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "status", nullable = false, length = 15)
    private String status;

    protected Penalty() {}

    public Penalty(
            UUID id, String subjectType, UUID subjectId, UUID shiftId, long amountVnd, String reason, String status) {
        super(id);
        this.subjectType = subjectType;
        this.subjectId = subjectId;
        this.shiftId = shiftId;
        this.amountVnd = amountVnd;
        this.reason = reason;
        this.status = status;
    }
}
