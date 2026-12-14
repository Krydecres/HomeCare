package vn.homecare.payment.client;

import org.springframework.stereotype.Component;

/** Default mocked e-invoice adapter (OQ-017, US-10-007). */
@Component
public class StubEInvoiceProvider implements EInvoiceProvider {

    @Override
    public EInvoiceIssueResult issueInvoice(
            String invoiceNumber, long totalVnd, String companyName, String taxCode, String address, String email) {
        return new EInvoiceIssueResult("EINV-" + invoiceNumber, "invoices/" + invoiceNumber + ".pdf");
    }
}
