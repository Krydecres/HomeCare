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
        double score = match ? 0.97 : 0.42;
        return new EkycResultResponse(
                null,
                match ? "MATCHED" : "MANUAL_REVIEW",
                score,
                score < 0.85,
                match ? "SUBMIT_REMAINING_DOCUMENTS" : "ADMIN_MANUAL_REVIEW");
    }

    private static String normalize(String value) {
        return value == null
                ? ""
                : value.strip().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+", " ");
    }
}
