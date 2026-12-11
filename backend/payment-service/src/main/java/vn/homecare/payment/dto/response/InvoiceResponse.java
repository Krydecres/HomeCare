package vn.homecare.payment.dto.response;

import java.time.Instant;
import java.util.UUID;

/** Payment receipt & e-invoice details (API-SV11-006, US-10-007). */
public record InvoiceResponse(
        UUID id,
        UUID paymentId,
        String invoiceNumber,
        String fileKey,
        String eInvoiceRef,
        String companyName,
        String taxCode,
        String companyAddress,
        String email,
        long totalVnd,
        Instant issuedAt) {}
