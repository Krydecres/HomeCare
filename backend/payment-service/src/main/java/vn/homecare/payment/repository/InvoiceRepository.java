package vn.homecare.payment.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.homecare.payment.entity.Invoice;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    @Query(value = "SELECT nextval('payment.invoice_seq')", nativeQuery = true)
    long nextInvoiceSequence();

    Optional<Invoice> findByPaymentId(UUID paymentId);
}
