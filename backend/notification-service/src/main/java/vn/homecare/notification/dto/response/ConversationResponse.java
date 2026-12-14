package vn.homecare.notification.dto.response;

import java.time.Instant;
import java.util.UUID;

/** API-SV12-013: state of the chat of a shift (open until 24 h after the shift, call window T−2h → T+2h). */
public record ConversationResponse(
        UUID shiftId,
        boolean open,
        Instant closedAt,
        boolean canCall,
        Instant callWindowStart,
        Instant callWindowEnd,
        String myRole) {}
