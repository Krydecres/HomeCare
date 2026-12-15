package vn.homecare.customer.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.customer.dto.request.CreateCareRecipientRequest;
import vn.homecare.customer.dto.request.UpdateCareRecipientRequest;
import vn.homecare.customer.dto.request.UpdateMatchingPreferencesRequest;
import vn.homecare.customer.dto.response.CareContextResponse;
import vn.homecare.customer.dto.response.CareRecipientResponse;
import vn.homecare.customer.dto.response.CareRecipientSummaryResponse;
import vn.homecare.customer.dto.response.ElderHomeResponse;
import vn.homecare.customer.dto.response.MatchingPreferencesResponse;
import vn.homecare.customer.entity.CareRecipient;
import vn.homecare.customer.entity.GuardianRole;

public interface CareRecipientService {
    List<CareRecipientSummaryResponse> listMyRecipients(Jwt jwt);

    CareRecipientResponse create(Jwt jwt, CreateCareRecipientRequest request);

    CareRecipientResponse getDetail(Jwt jwt, UUID id);

    CareRecipientResponse update(Jwt jwt, UUID id, UpdateCareRecipientRequest request);

    MatchingPreferencesResponse updateMatchingPreferences(Jwt jwt, UUID id, UpdateMatchingPreferencesRequest request);

    MatchingPreferencesResponse getMatchingPreferences(Jwt jwt, UUID id);

    ElderHomeResponse getElderHome(Jwt jwt);

    CareContextResponse getInternalCareContext(UUID id);

    CareRecipient requireManagedRecipient(Jwt jwt, UUID recipientId, GuardianRole minRole);
}
