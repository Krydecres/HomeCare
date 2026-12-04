package vn.homecare.customer.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.customer.dto.request.ReplaceEmergencyContactsRequest;
import vn.homecare.customer.dto.response.EmergencyContactResponse;

public interface EmergencyContactService {
    List<EmergencyContactResponse> listContacts(Jwt jwt, UUID careRecipientId);

    List<EmergencyContactResponse> replaceContacts(
            Jwt jwt, UUID careRecipientId, ReplaceEmergencyContactsRequest request);
}
