package vn.homecare.caregiver.client;

import java.time.LocalDate;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import vn.homecare.caregiver.dto.request.EkycRequest;
import vn.homecare.caregiver.dto.response.EkycResultResponse;

@Component
@Primary
public class MockEkycProvider implements EkycProvider {
    @Override
    public EkycResultResponse verify(EkycRequest request, String profileName, LocalDate profileDateOfBirth) {
        boolean match = normalize(request.fullName()).equals(normalize(profileName))
                && request.dateOfBirth() != null
                && request.dateOfBirth().equals(profileDateOfBirth);
        // A mock cannot read a chip or compare biometric images. Never auto-approve identity.
        return new EkycResultResponse(
                null,
                match ? "MANUAL_REVIEW" : "DETAILS_MISMATCH",
                0,
                true,
                match ? "ADMIN_MANUAL_REVIEW" : "CORRECT_PROFILE");
    }

    private static String normalize(String value) {
        return value == null
                ? ""
                : value.strip().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ");
    }
}
