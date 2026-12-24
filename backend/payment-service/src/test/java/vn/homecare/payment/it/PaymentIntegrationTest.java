package vn.homecare.payment.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.payment.client.AffiliationContractResponse;
import vn.homecare.payment.client.BookingAmountClient;
import vn.homecare.payment.client.BookingAmountView;
import vn.homecare.payment.client.BookingShiftView;
import vn.homecare.payment.client.CaregiverAffiliationClient;
import vn.homecare.payment.client.CatalogPolicyClient;
import vn.homecare.payment.client.PolicyVersionView;
import vn.homecare.payment.client.VnpayGateway;
import vn.homecare.payment.service.RevenueSplitService;

/**
 * End-to-end integration test for payment-service against real PostgreSQL + Flyway schema (US-10-001..015).
 */
@Testcontainers
@SpringBootTest(
        properties = {
            "eureka.client.enabled=false",
            "spring.cloud.config.enabled=false",
            "spring.config.import=",
            "spring.flyway.schemas=payment",
            "spring.flyway.default-schema=payment",
            "spring.flyway.create-schemas=true",
            "spring.flyway.locations=filesystem:src/main/resources/db/migration",
            "KC_SECRET_PAYMENT_SERVICE=test-only",
            "homecare.outbox.poll-interval=PT1H",
            "homecare.payment.release-poll-delay=PT1H",
            "homecare.payment.vnpay-tmn-code=HC_IT_TMN",
            "homecare.payment.vnpay-hash-secret=it-vnpay-hmac-secret-test-key"
        })
@AutoConfigureMockMvc
class PaymentIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private static final String TEST_ENC_KEY = generateAesKeyBase64();

    private static String generateAesKeyBase64() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("homecare.security.encryption-key", () -> TEST_ENC_KEY);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    VnpayGateway vnpayGateway;

    @Autowired
    RevenueSplitService revenueSplitService;

    @MockitoBean
    BookingAmountClient bookingAmountClient;

    @MockitoBean
    CatalogPolicyClient catalogPolicyClient;

    @MockitoBean
    CaregiverAffiliationClient affiliationClient;

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @Test
    @DisplayName("Full payment -> VNPay signed IPN -> escrow ledger -> 3-way split -> encrypted bank -> XLSX report")
    void fullPaymentEscrowSplitBankAndReportFlow() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID caregiverId = UUID.randomUUID();
        UUID caregiverAccountId = UUID.randomUUID();
        UUID partnerOrgId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();

        when(bookingAmountClient.getBooking(bookingId))
                .thenReturn(new BookingAmountView(
                        bookingId,
                        "BK-900001",
                        customerId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "ONE_TIME",
                        "PENDING_PAYMENT",
                        2,
                        500_000L,
                        "21550",
                        Instant.now().plusSeconds(900),
                        List.of()));
        when(bookingAmountClient.getShift(shiftId))
                .thenReturn(new BookingShiftView(
                        shiftId,
                        bookingId,
                        "BK-900001",
                        "SH-900001",
                        customerId,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        Instant.now().minusSeconds(14400),
                        Instant.now(),
                        "COMPLETED",
                        caregiverId,
                        caregiverAccountId,
                        null,
                        null,
                        500_000L,
                        2,
                        "21550",
                        "Nhà riêng"));
        when(catalogPolicyClient.getActivePolicy())
                .thenReturn(new PolicyVersionView(
                        UUID.randomUUID(),
                        2,
                        Map.of(),
                        Map.of("C3", 2000),
                        500,
                        10_000L,
                        100_000L,
                        24,
                        Map.of(),
                        Instant.now(),
                        "ACTIVE",
                        "admin",
                        null,
                        Instant.now()));
        when(affiliationClient.getCaregiverIdByAccountId(caregiverAccountId)).thenReturn(caregiverId);
        when(affiliationClient.getAffiliation(caregiverId))
                .thenReturn(new AffiliationContractResponse(
                        caregiverId,
                        caregiverAccountId,
                        "Nguyễn Thị Bình",
                        "C3",
                        partnerOrgId,
                        "BV Gia Lai",
                        500,
                        true,
                        false));

        var customerToken = jwt().jwt(j -> j.subject("kc-cust")
                        .claim("accountId", customerId.toString())
                        .claim("roles", List.of("CUSTOMER")))
                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));

        MvcResult payRes = mvc.perform(post("/api/v1/payments")
                        .with(customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":\"" + bookingId + "\",\"gateway\":\"VNPAY\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountVnd").value(500_000))
                .andReturn();
        JsonNode payNode = jsonMapper.readTree(payRes.getResponse().getContentAsString());
        String txnRef = payNode.get("gatewayTxnRef").asString();

        // Signed VNPay IPN
        Map<String, String> ipnParams = new TreeMap<>(Map.of(
                "vnp_TmnCode", "HC_IT_TMN",
                "vnp_TxnRef", txnRef,
                "vnp_Amount", "50000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00",
                "vnp_TransactionNo", "1400999"));
        ipnParams.put("vnp_SecureHash", vnpayGateway.signParams(ipnParams));

        var ipnCall = get("/api/v1/payments/vnpay/ipn");
        for (Map.Entry<String, String> entry : ipnParams.entrySet()) {
            ipnCall.param(entry.getKey(), entry.getValue());
        }
        mvc.perform(ipnCall)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value("00"));

        // 3-way split on shift completion
        revenueSplitService.recordShiftCompletion(shiftId, Instant.parse("2026-12-10T10:00:00Z"));

        // Verify double-entry ledger balance invariant: total debit == total credit
        Long netImbalance = jdbc.queryForObject(
                "SELECT COALESCE(SUM(debit_vnd) - SUM(credit_vnd), 0) FROM payment.ledger_entries", Long.class);
        assertThat(netImbalance).isZero();

        // Verify hospital share (5% of 500k = 25k) credited to partner wallet & settlement, and caregiver wallet keyed
        // by caregiverAccountId (394k)
        Long partnerPending = jdbc.queryForObject(
                "SELECT pending_vnd FROM payment.wallets WHERE owner_type = 'PARTNER_ORG' AND owner_id = ?",
                Long.class,
                partnerOrgId);
        assertThat(partnerPending).isEqualTo(25_000L);
        Long settlementShare = jdbc.queryForObject(
                "SELECT share_vnd FROM payment.partner_settlements WHERE partner_org_id = ?", Long.class, partnerOrgId);
        assertThat(settlementShare).isEqualTo(25_000L);
        Long caregiverPending = jdbc.queryForObject(
                "SELECT pending_vnd FROM payment.wallets WHERE owner_type = 'CAREGIVER' AND owner_id = ?",
                Long.class,
                caregiverAccountId);
        assertThat(caregiverPending).isEqualTo(394_000L);

        // Verify Caregiver wallet & earnings (authenticated by caregiverAccountId)
        var caregiverToken = jwt().jwt(j -> j.subject("kc-cg")
                        .claim("accountId", caregiverAccountId.toString())
                        .claim("roles", List.of("CAREGIVER"))
                        .claim("otpVerified", true))
                .authorities(new SimpleGrantedAuthority("ROLE_CAREGIVER"));

        mvc.perform(get("/api/v1/wallets/me").with(caregiverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingVnd").value(394_000));

        // Register encrypted bank account (AES-256-GCM) with eKYC name verification via caregiverId
        mvc.perform(
                        put("/api/v1/bank-accounts/me")
                                .with(caregiverToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"bankCode\":\"VCB\",\"accountNumber\":\"0999888777\",\"holderName\":\"TRAN VAN SAI\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errorCode").value("NAME_MISMATCH"));

        mvc.perform(
                        put("/api/v1/bank-accounts/me")
                                .with(caregiverToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"bankCode\":\"VCB\",\"accountNumber\":\"0999888777\",\"holderName\":\"NGUYEN THI BINH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maskedAccountNumber").value("****8777"));

        String encAcc = jdbc.queryForObject(
                "SELECT account_number_enc FROM payment.bank_accounts WHERE owner_id = ?::uuid",
                String.class,
                caregiverAccountId.toString());
        assertThat(encAcc).startsWith("v2:");

        // Fraud-suspended caregiver resolved by profile ID must be blocked from payout (403 PAYOUT_FROZEN)
        when(affiliationClient.getAffiliation(caregiverId))
                .thenReturn(new AffiliationContractResponse(
                        caregiverId,
                        caregiverAccountId,
                        "Nguyễn Thị Bình",
                        "C3",
                        partnerOrgId,
                        "BV Gia Lai",
                        500,
                        true,
                        true));
        mvc.perform(post("/api/v1/payouts")
                        .with(caregiverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountVnd\":150000}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("PAYOUT_FROZEN"));

        // Partner settlement visible without customer PII
        var partnerToken = jwt().jwt(j -> j.subject("kc-partner")
                        .claim("accountId", UUID.randomUUID().toString())
                        .claim("partnerOrgId", partnerOrgId.toString())
                        .claim("roles", List.of("PARTNER_ORG")))
                .authorities(new SimpleGrantedAuthority("ROLE_PARTNER_ORG"));

        mvc.perform(get("/api/v1/partner/settlements/2026-12/lines").with(partnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].partnerShareVnd").value(25_000));

        // Accountant XLSX revenue export
        var accountantToken = jwt().jwt(j -> j.subject("kc-acc")
                        .claim("accountId", UUID.randomUUID().toString())
                        .claim("roles", List.of("ACCOUNTANT")))
                .authorities(new SimpleGrantedAuthority("ROLE_ACCOUNTANT"));

        MvcResult xlsxRes = mvc.perform(
                        get("/api/v1/admin/reports/revenue/export").with(accountantToken))
                .andExpect(status().isOk())
                .andReturn();
        byte[] xlsxBytes = xlsxRes.getResponse().getContentAsByteArray();
        assertThat(xlsxBytes).hasSizeGreaterThan(100);
        assertThat(xlsxBytes[0]).isEqualTo((byte) 'P');
        assertThat(xlsxBytes[1]).isEqualTo((byte) 'K');
    }
}
