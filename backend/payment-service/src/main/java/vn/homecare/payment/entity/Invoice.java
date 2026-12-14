package vn.homecare.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import vn.homecare.common.security.EncryptedStringConverter;

/** Tax/receipt invoice tied to a succeeded payment (DD-0118, US-10-007). */
@Entity
@Table(name = "invoices")
@Getter
public class Invoice extends BaseEntity {

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "invoice_number", nullable = false, unique = true, length = 30)
    private String invoiceNumber;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "file_key_enc", nullable = false)
    private String fileKey;

    @Column(name = "e_invoice_ref", length = 64)
    private String eInvoiceRef;

    @Column(name = "company_name", length = 200)
    private String companyName;

    @Column(name = "tax_code", length = 30)
    private String taxCode;

    @Column(name = "company_address")
    private String companyAddress;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "total_vnd", nullable = false)
    private long totalVnd;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    protected Invoice() {}

    public Invoice(
            UUID id,
            UUID paymentId,
            UUID customerId,
            String invoiceNumber,
            String fileKey,
            String eInvoiceRef,
            String companyName,
            String taxCode,
            String companyAddress,
            String email,
            long totalVnd,
            Instant issuedAt) {
        super(id);
        this.paymentId = paymentId;
        this.customerId = customerId;
        this.invoiceNumber = invoiceNumber;
        this.fileKey = fileKey;
        this.eInvoiceRef = eInvoiceRef;
        this.companyName = companyName;
        this.taxCode = taxCode;
        this.companyAddress = companyAddress;
        this.email = email;
        this.totalVnd = totalVnd;
        this.issuedAt = issuedAt;
    }
}
