package vn.homecare.payment.client;

/** E-invoice provider contract mocked in this project per OQ-017 (NM-0115, US-10-007). */
public interface EInvoiceProvider {

    EInvoiceIssueResult issueInvoice(
            String invoiceNumber, long totalVnd, String companyName, String taxCode, String address, String email);

    record EInvoiceIssueResult(String eInvoiceRef, String fileKey) {}
}
