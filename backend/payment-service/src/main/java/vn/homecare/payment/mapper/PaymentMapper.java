package vn.homecare.payment.mapper;

import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.payment.dto.response.InvoiceResponse;
import vn.homecare.payment.dto.response.PaymentHistoryResponse;
import vn.homecare.payment.dto.response.RefundResponse;
import vn.homecare.payment.entity.Invoice;
import vn.homecare.payment.entity.Payment;
import vn.homecare.payment.entity.Refund;

@Mapper
public interface PaymentMapper {

    @Mapping(target = "gateway", expression = "java(payment.getGateway().name())")
    @Mapping(target = "status", expression = "java(payment.getStatus().name())")
    @Mapping(target = "paymentPurpose", expression = "java(payment.getPaymentPurpose().name())")
    @Mapping(target = "invoiceId", source = "invoiceId")
    PaymentHistoryResponse toHistory(Payment payment, UUID invoiceId);

    InvoiceResponse toInvoice(Invoice invoice);

    @Mapping(target = "refundType", expression = "java(refund.getRefundType().name())")
    @Mapping(target = "status", expression = "java(refund.getStatus().name())")
    RefundResponse toRefund(Refund refund);
}
