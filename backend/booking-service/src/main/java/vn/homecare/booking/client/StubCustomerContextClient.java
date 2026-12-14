package vn.homecare.booking.client;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Local-dev stub for customer-service (R-37). Active ONLY when {@code stub} profile is enabled; never in default/prod.
 */
@Component
@Profile("stub")
public class StubCustomerContextClient implements CustomerContextClient {

    @Override
    public CareContextView getCareContext(UUID id) {
        return new CareContextView(
                id,
                UUID.nameUUIDFromBytes(("customer-" + id).getBytes()),
                null,
                "Bà Nguyễn Thị Lan",
                "ELDERLY",
                "ASSISTED",
                "ALERT",
                "PARTIAL",
                false,
                false,
                true,
                false,
                null,
                List.of(),
                "HOME",
                "21550",
                13.7589,
                109.2185,
                false,
                null,
                null,
                null,
                null,
                null,
                Map.of(),
                List.of(new CareContextView.CareContextEmergencyContactView(
                        "Anh Phạm Minh Tuấn", "0912345678", "Con trai", (short) 1, true)));
    }
}
