package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

/** Caregiver or Partner Organization wallet tracking pending & available VND balances (DD-0112). */
@Entity
@Table(name = "wallets")
@Getter
public class Wallet extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "owner_type", nullable = false, length = 15)
    private WalletOwnerType ownerType;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "pending_vnd", nullable = false)
    private long pendingVnd;

    @Column(name = "available_vnd", nullable = false)
    private long availableVnd;

    @Column(name = "payout_locked_until")
    private Instant payoutLockedUntil;

    protected Wallet() {}

    public Wallet(UUID id, WalletOwnerType ownerType, UUID ownerId) {
        super(id);
        this.ownerType = ownerType;
        this.ownerId = ownerId;
        this.pendingVnd = 0L;
        this.availableVnd = 0L;
    }

    public void addPending(long amountVnd) {
        this.pendingVnd += amountVnd;
    }

    public void addAvailable(long amountVnd) {
        this.availableVnd += amountVnd;
    }

    public void releasePendingToAvailable(long amountVnd) {
        long releasable = Math.min(this.pendingVnd, amountVnd);
        this.pendingVnd -= releasable;
        this.availableVnd += releasable;
    }

    public void reverseBalance(long amountVnd) {
        if (this.pendingVnd >= amountVnd) {
            this.pendingVnd -= amountVnd;
        } else {
            long rem = amountVnd - this.pendingVnd;
            this.pendingVnd = 0L;
            this.availableVnd = Math.max(0L, this.availableVnd - rem);
        }
    }

    public void holdForPayout(long amountVnd) {
        if (this.availableVnd < amountVnd) {
            throw new IllegalStateException("Insufficient available balance");
        }
        this.availableVnd -= amountVnd;
    }

    public void refundFailedPayout(long amountVnd) {
        this.availableVnd += amountVnd;
    }

    public void lockPayoutUntil(Instant lockedUntil) {
        this.payoutLockedUntil = lockedUntil;
    }

    public boolean isPayoutLocked(Instant now) {
        return payoutLockedUntil != null && payoutLockedUntil.isAfter(now);
    }
}
