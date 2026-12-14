package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Payment transaction with gateway ref & escrow tracking (DD-0109, DD-0110). */
@Entity
@Table(name = "payments")
@Getter
public class Payment extends BaseEntity {

    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "gateway", nullable = false, length = 10)
    private PaymentGatewayType gateway;

    @Column(name = "gateway_txn_ref", nullable = false, unique = true, length = 64)
    private String gatewayTxnRef;

    @Column(name = "amount_vnd", nullable = false)
    private long amountVnd;

    @Column(name = "refunded_vnd", nullable = false)
    private long refundedVnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_purpose", nullable = false, length = 20)
    private PaymentPurpose paymentPurpose;

    @Column(name = "target_caregiver_id")
    private UUID targetCaregiverId;

    @Column(name = "shift_id")
    private UUID shiftId;

    @Column(name = "gateway_order_url")
    private String gatewayOrderUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_callback", columnDefinition = "jsonb")
    private String rawCallback;

    @Column(name = "paid_at")
    private Instant paidAt;

    protected Payment() {}

    public Payment(
            UUID id,
            UUID bookingId,
            UUID customerId,
            PaymentGatewayType gateway,
            String gatewayTxnRef,
            long amountVnd,
            PaymentPurpose paymentPurpose,
            UUID targetCaregiverId,
            UUID shiftId,
            String gatewayOrderUrl) {
        super(id);
        this.bookingId = bookingId;
        this.customerId = customerId;
        this.gateway = gateway;
        this.gatewayTxnRef = gatewayTxnRef;
        this.amountVnd = amountVnd;
        this.refundedVnd = 0L;
        this.status = PaymentStatus.PENDING;
        this.paymentPurpose = paymentPurpose;
        this.targetCaregiverId = targetCaregiverId;
        this.shiftId = shiftId;
        this.gatewayOrderUrl = gatewayOrderUrl;
    }

    public long remainingRefundableVnd() {
        return Math.max(0L, amountVnd - refundedVnd);
    }

    public void markSucceeded(Instant paidAt, String rawCallbackJson) {
        this.status = PaymentStatus.SUCCEEDED;
        this.paidAt = paidAt;
        this.rawCallback = rawCallbackJson;
    }

    public void markFailed(String rawCallbackJson) {
        this.status = PaymentStatus.FAILED;
        this.rawCallback = rawCallbackJson;
    }

    public void applyRefund(long refundAmountVnd) {
        this.refundedVnd += refundAmountVnd;
        this.status = this.refundedVnd >= this.amountVnd ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED;
    }
}
