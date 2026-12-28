package vn.homecare.payment.service;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.request.EarningSearchRequest;
import vn.homecare.payment.dto.response.EarningLineResponse;

/** Caregiver per-shift earning breakdown and 24h pending->available escrow release (US-10-004, OQ-029). */
public interface EarningService {

    Page<EarningLineResponse> listMyEarnings(Jwt jwt, EarningSearchRequest request);

    int releaseEligibleEarnings();

    void holdEarningsForDispute(UUID bookingId);

    void holdPendingEarningsForSuspendedCaregiver(UUID caregiverId);

    void releaseDisputedEarnings(UUID bookingId, boolean favorCustomer);
}
