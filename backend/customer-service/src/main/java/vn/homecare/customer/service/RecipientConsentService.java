package vn.homecare.customer.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.customer.dto.request.RecordRecipientConsentRequest;
import vn.homecare.customer.dto.response.RecipientConsentResponse;

public interface RecipientConsentService {
    List<RecipientConsentResponse> listConsents(Jwt jwt, UUID careRecipientId);

    RecipientConsentResponse recordConsent(Jwt jwt, UUID careRecipientId, RecordRecipientConsentRequest request);
}
