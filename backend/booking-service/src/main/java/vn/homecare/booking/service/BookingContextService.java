package vn.homecare.booking.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.client.CareContextView;
import vn.homecare.booking.client.PolicyVersionView;
import vn.homecare.booking.client.PriceQuoteQuery;
import vn.homecare.booking.client.PriceQuoteView;
import vn.homecare.booking.client.ServiceRequirementView;

/**
 * Shared synchronous lookups and validation against customer-service and catalog-service (R-07, R-37).
 */
public interface BookingContextService {

    CareContextView requireAccessibleCareContext(Jwt jwt, UUID careRecipientId);

    void validateRecipientReadiness(CareContextView context);

    void validateServiceAreaActive(String wardCode);

    ServiceRequirementView requireServiceRequirements(UUID careServiceId);

    void validateLocationCompatibility(
            CareContextView context, ServiceRequirementView requirements, String bookingType);

    PriceQuoteView calculatePriceQuote(PriceQuoteQuery query);

    PolicyVersionView getActivePolicy();
}
