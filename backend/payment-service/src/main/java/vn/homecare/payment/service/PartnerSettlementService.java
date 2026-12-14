package vn.homecare.payment.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.request.ReportSettlementDiscrepancyRequest;
import vn.homecare.payment.dto.response.PartnerSettlementLineResponse;
import vn.homecare.payment.dto.response.PartnerSettlementResponse;
import vn.homecare.payment.dto.response.ReconciliationExceptionResponse;

/** Partner hospital monthly settlement review, confirmation & dispute logging (US-10-015, API-SV11-023..026). */
public interface PartnerSettlementService {

    Page<PartnerSettlementResponse> listPartnerSettlements(Jwt jwt, Pageable pageable);

    Page<PartnerSettlementLineResponse> listSettlementLines(Jwt jwt, String period, Pageable pageable);

    PartnerSettlementResponse confirmSettlement(Jwt jwt, String period);

    ReconciliationExceptionResponse reportDiscrepancy(
            Jwt jwt, String period, ReportSettlementDiscrepancyRequest request);
}
