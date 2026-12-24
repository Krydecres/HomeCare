package vn.homecare.caregiver.client;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.homecare.caregiver.dto.request.CaregiverCancelShiftRequest;
import vn.homecare.caregiver.dto.response.ShiftSummaryResponse;

@Component
@Profile("stub")
public class BookingLeaveClientStub implements BookingLeaveClient {
    @Override
    public List<ShiftSummaryResponse> listMyShifts(String authorization, Instant from, Instant to) {
        return List.of();
    }

    @Override
    public void cancelShift(String authorization, UUID id, CaregiverCancelShiftRequest request) {
        throw new UnsupportedOperationException("Stub cannot transfer assigned shifts");
    }
}
