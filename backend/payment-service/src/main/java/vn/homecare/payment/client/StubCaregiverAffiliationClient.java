package vn.homecare.payment.client;

import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** R-37 local stub for caregiver-service account lookup (API-SV06-055) and affiliation contract (API-SV06-037). */
@Component
@Profile("stub")
public class StubCaregiverAffiliationClient implements CaregiverAffiliationClient {

    private static final UUID DEFAULT_PARTNER_ORG = UUID.fromString("00000000-0000-7000-8000-000000000301");

    @Override
    public UUID getCaregiverIdByAccountId(UUID accountId) {
        return accountId;
    }

    @Override
    public AffiliationContractResponse getAffiliation(UUID caregiverId) {
        return new AffiliationContractResponse(
                caregiverId,
                caregiverId,
                "Nguyen Van An",
                "C3",
                DEFAULT_PARTNER_ORG,
                "Benh vien Da khoa Gia Lai",
                500,
                true,
                false);
    }
}
