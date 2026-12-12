package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import vn.homecare.common.security.EncryptedStringConverter;

/** Encrypted bank account used for payouts; holder name must match eKYC name (DD-0114, US-10-005). */
@Entity
@Table(name = "bank_accounts")
@Getter
public class BankAccount extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "owner_type", nullable = false, length = 15)
    private WalletOwnerType ownerType;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "bank_code", nullable = false, length = 10)
    private String bankCode;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "account_number_enc", nullable = false)
    private String accountNumber;

    @Column(name = "account_last4", nullable = false, length = 4)
    private String accountLast4;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "holder_name_enc", nullable = false)
    private String holderName;

    @Column(name = "verified", nullable = false)
    private boolean verified;

    protected BankAccount() {}

    public BankAccount(
            UUID id,
            WalletOwnerType ownerType,
            UUID ownerId,
            String bankCode,
            String accountNumber,
            String holderName,
            boolean verified) {
        super(id);
        this.ownerType = ownerType;
        this.ownerId = ownerId;
        this.bankCode = bankCode;
        this.accountNumber = accountNumber;
        this.accountLast4 =
                accountNumber.length() <= 4 ? accountNumber : accountNumber.substring(accountNumber.length() - 4);
        this.holderName = holderName;
        this.verified = verified;
    }

    public void updateDetails(String bankCode, String accountNumber, String holderName, boolean verified) {
        this.bankCode = bankCode;
        this.accountNumber = accountNumber;
        this.accountLast4 =
                accountNumber.length() <= 4 ? accountNumber : accountNumber.substring(accountNumber.length() - 4);
        this.holderName = holderName;
        this.verified = verified;
    }
}
