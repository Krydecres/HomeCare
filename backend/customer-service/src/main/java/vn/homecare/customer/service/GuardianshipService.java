package vn.homecare.customer.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.customer.dto.request.InviteGuardianRequest;
import vn.homecare.customer.dto.response.GuardianshipResponse;

public interface GuardianshipService {
    List<GuardianshipResponse> listGuardians(Jwt jwt, UUID careRecipientId);

    GuardianshipResponse invite(Jwt jwt, UUID careRecipientId, InviteGuardianRequest request);

    GuardianshipResponse acceptInvitation(Jwt jwt, String token);

    void revoke(Jwt jwt, UUID careRecipientId, UUID guardianshipId);
}
