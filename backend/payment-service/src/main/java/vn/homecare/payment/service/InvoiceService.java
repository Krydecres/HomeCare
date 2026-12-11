package vn.homecare.payment.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.response.InvoiceResponse;
import vn.homecare.payment.entity.Payment;

/** Receipt & e-invoice issuance and owner-only retrieval (US-10-007, API-SV11-006). */
public interface InvoiceService {

    void issueForPayment(Payment payment, String companyName, String taxCode, String address, String email);

    InvoiceResponse getInvoice(Jwt jwt, UUID invoiceId);
}
