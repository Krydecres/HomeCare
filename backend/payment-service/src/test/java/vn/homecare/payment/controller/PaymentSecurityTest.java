package vn.homecare.payment.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.homecare.common.config.CommonSecurityAutoConfiguration;
import vn.homecare.common.config.CommonWebAutoConfiguration;
import vn.homecare.payment.dto.response.MomoIpnResponse;
import vn.homecare.payment.dto.response.RevenueReportResponse;
import vn.homecare.payment.dto.response.VnpayIpnResponse;
import vn.homecare.payment.service.BankAccountService;
import vn.homecare.payment.service.EarningService;
import vn.homecare.payment.service.InvoiceService;
import vn.homecare.payment.service.PartnerSettlementService;
import vn.homecare.payment.service.PaymentCallbackService;
import vn.homecare.payment.service.PaymentService;
import vn.homecare.payment.service.PayoutBatchService;
import vn.homecare.payment.service.PayoutService;
import vn.homecare.payment.service.ReconciliationService;
import vn.homecare.payment.service.RefundService;
import vn.homecare.payment.service.RevenueReportService;
import vn.homecare.payment.service.RevenueSplitService;
import vn.homecare.payment.service.WalletService;

/**
 * RBAC enforcement tests for every payment-service controller (13_RBAC, US-15-005, R-35).
 */
@WebMvcTest({
    PaymentController.class,
    PaymentCallbackController.class,
    InvoiceController.class,
    TipController.class,
    WalletController.class,
    BankAccountController.class,
    PayoutController.class,
    AdminPayoutController.class,
    AdminRefundController.class,
    ReconciliationController.class,
    RevenueReportController.class,
    PartnerSettlementController.class,
    InternalEarningEstimateController.class
})
@ImportAutoConfiguration({CommonSecurityAutoConfiguration.class, CommonWebAutoConfiguration.class})
class PaymentSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @MockitoBean
    PaymentService paymentService;

    @MockitoBean
    PaymentCallbackService callbackService;

    @MockitoBean
    InvoiceService invoiceService;

    @MockitoBean
    WalletService walletService;

    @MockitoBean
    EarningService earningService;

    @MockitoBean
    BankAccountService bankAccountService;

    @MockitoBean
    PayoutService payoutService;

    @MockitoBean
    PayoutBatchService payoutBatchService;

    @MockitoBean
    RefundService refundService;

    @MockitoBean
    ReconciliationService reconciliationService;

    @MockitoBean
    RevenueReportService revenueReportService;

    @MockitoBean
    PartnerSettlementService partnerSettlementService;

    @MockitoBean
    RevenueSplitService revenueSplitService;

    @Test
    void earningEstimateAllowsOnlyServiceAccounts() throws Exception {
        String path = "/internal/v1/earnings/estimate";
        for (String role : new String[] {"CUSTOMER", "CAREGIVER", "DISPATCHER", "ADMIN"}) {
            mvc.perform(get(path)
                            .param("grossVnd", "200000")
                            .param("caregiverId", UUID.randomUUID().toString())
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get(path)
                        .param("grossVnd", "200000")
                        .param("caregiverId", UUID.randomUUID().toString())
                        .with(as("SYSTEM")))
                .andExpect(status().isOk());
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, String body) {
        return builder.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static RequestPostProcessor as(String... roles) {
        return jwt().authorities(java.util.Arrays.stream(roles)
                .map(r -> (org.springframework.security.core.GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList());
    }

    @Test
    @DisplayName("US-10-001 (R-35): protected endpoints require auth (401); signed webhooks permit anonymous calls")
    void anonymousAccessEnforced() throws Exception {
        mvc.perform(get("/api/v1/payments/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/wallets/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/admin/payouts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/partner/settlements")).andExpect(status().isUnauthorized());

        when(callbackService.handleVnpayIpn(any(), any())).thenReturn(VnpayIpnResponse.fail("97", "INVALID_SIGNATURE"));
        mvc.perform(get("/api/v1/payments/vnpay/ipn").param("vnp_TxnRef", "X")).andExpect(status().isOk());

        when(callbackService.handleMomoIpn(any())).thenReturn(MomoIpnResponse.fail(10, "INVALID_SIGNATURE"));
        String momoBody = "{\"partnerCode\":\"P\",\"orderId\":\"O\",\"requestId\":\"R\",\"amount\":1000,"
                + "\"resultCode\":0,\"signature\":\"bad\"}";
        mvc.perform(json(post("/api/v1/payments/momo/ipn"), momoBody)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("US-15-005 (13_RBAC): CUSTOMER, CAREGIVER, CAREGIVER_PENDING, ADMIN blocked from ACCOUNTANT endpoints")
    void accountantEndpointsEnforceStrictRole() throws Exception {
        UUID id = UUID.randomUUID();
        String batchBody = "{\"payoutIds\":[\"" + id + "\"]}";
        String refundBody = "{\"paymentId\":\"" + id + "\",\"amountVnd\":100000,\"reason\":\"Test\"}";
        String reconBody = "{\"runDate\":\"2026-12-11\",\"source\":\"VNPAY\"}";

        for (String role : new String[] {
            "CUSTOMER", "CAREGIVER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "PARTNER_ORG", "ADMIN"
        }) {
            mvc.perform(get("/api/v1/admin/payouts").with(as(role))).andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/admin/payout-batches"), batchBody).with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/admin/refunds"), refundBody).with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/admin/reconciliation-runs"), reconBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/admin/reports/revenue/export").with(as(role)))
                    .andExpect(status().isForbidden());
        }

        when(payoutService.searchPayouts(any())).thenReturn(Page.empty());
        mvc.perform(get("/api/v1/admin/payouts").with(as("ACCOUNTANT"))).andExpect(status().isOk());

        when(revenueReportService.getRevenueReport(any()))
                .thenReturn(new RevenueReportResponse(
                        LocalDate.now(), LocalDate.now(), "2026-12", 0L, 0L, 0L, 0L, 0L, 0L, 0L));
        mvc.perform(get("/api/v1/admin/reports/revenue").with(as("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/admin/reports/revenue").with(as("ACCOUNTANT"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("US-10-004 / US-10-015: ví/rút tiền chỉ CAREGIVER; đối soát bệnh viện chỉ PARTNER_ORG")
    void walletAndPartnerRolesStrictlyIsolated() throws Exception {
        String bankBody = "{\"bankCode\":\"VCB\",\"accountNumber\":\"0123456789\",\"holderName\":\"TEST\"}";
        String payoutBody = "{\"amountVnd\":200000}";

        for (String role : new String[] {
            "CUSTOMER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "ACCOUNTANT", "PARTNER_ORG", "ADMIN"
        }) {
            mvc.perform(get("/api/v1/wallets/me").with(as(role))).andExpect(status().isForbidden());
            mvc.perform(json(put("/api/v1/bank-accounts/me"), bankBody).with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/payouts"), payoutBody).with(as(role)))
                    .andExpect(status().isForbidden());
        }

        for (String role :
                new String[] {"CUSTOMER", "CAREGIVER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "ACCOUNTANT", "ADMIN"
                }) {
            mvc.perform(get("/api/v1/partner/settlements").with(as(role))).andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/partner/settlements/2026-11/confirmation").with(as(role)))
                    .andExpect(status().isForbidden());
        }

        when(partnerSettlementService.listPartnerSettlements(any(), any())).thenReturn(Page.empty());
        mvc.perform(get("/api/v1/partner/settlements").with(as("PARTNER_ORG"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("US-15-005: kiểm tra 403 đầy đủ cho mọi endpoint thanh toán, ví, hóa đơn, tip, duyệt chi & đối soát")
    void allRemainingPaymentEndpointsEnforce403() throws Exception {
        UUID id = UUID.randomUUID();
        String paidBody = "{\"externalBatchRef\":\"VCB-BATCH-01\"}";
        String reconResolveBody = "{\"resolutionNote\":\"Đã khớp sao kê ngân hàng\"}";
        String discrepancyBody = "{\"shiftId\":\"" + id + "\",\"expectedShareVnd\":50000,\"note\":\"Chênh lệch 1 ca\"}";
        String addPayBody = "{\"amountVnd\":100000,\"gateway\":\"VNPAY\",\"reason\":\"Gia hạn 1 giờ\"}";
        String tipBody =
                "{\"bookingId\":\"" + id + "\",\"shiftId\":\"" + id + "\",\"amountVnd\":50000,\"gateway\":\"MOMO\"}";

        for (String role : new String[] {
            "CUSTOMER", "CAREGIVER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "PARTNER_ORG", "ADMIN"
        }) {
            mvc.perform(post("/api/v1/admin/payout-batches/" + id + "/approval").with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/admin/payout-batches/" + id + "/paid"), paidBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/admin/refunds/" + id + "/approval").with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/admin/reconciliation-exceptions").with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/admin/reconciliation-exceptions/" + id + "/resolution"), reconResolveBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }

        for (String role : new String[] {"CAREGIVER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "PARTNER_ORG"}) {
            mvc.perform(get("/api/v1/invoices/" + id).with(as(role))).andExpect(status().isForbidden());
        }

        for (String role :
                new String[] {"CUSTOMER", "CAREGIVER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "ACCOUNTANT", "ADMIN"
                }) {
            mvc.perform(get("/api/v1/partner/settlements/2026-11/lines").with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/partner/settlements/2026-11/discrepancies"), discrepancyBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
        }

        for (String role : new String[] {
            "CAREGIVER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "ACCOUNTANT", "PARTNER_ORG", "ADMIN"
        }) {
            mvc.perform(json(post("/api/v1/bookings/" + id + "/additional-payments"), addPayBody)
                            .with(as(role)))
                    .andExpect(status().isForbidden());
            mvc.perform(json(post("/api/v1/tips"), tipBody).with(as(role))).andExpect(status().isForbidden());
        }

        for (String role : new String[] {
            "CUSTOMER", "CAREGIVER_PENDING", "ELDER", "DISPATCHER", "ACCOUNTANT", "PARTNER_ORG", "ADMIN"
        }) {
            mvc.perform(get("/api/v1/wallets/me/earnings").with(as(role))).andExpect(status().isForbidden());
        }
    }
}
