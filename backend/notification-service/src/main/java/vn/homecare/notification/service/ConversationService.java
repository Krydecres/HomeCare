package vn.homecare.notification.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.notification.dto.request.RequestMaskedCallRequest;
import vn.homecare.notification.dto.request.SendMessageRequest;
import vn.homecare.notification.dto.response.AttachmentResponse;
import vn.homecare.notification.dto.response.ConversationResponse;
import vn.homecare.notification.dto.response.MaskedCallResponse;
import vn.homecare.notification.dto.response.MessageResponse;

/** In-app chat of a shift with masked contact details, photos and masked calls (US-11-003, US-11-004). */
public interface ConversationService {

    ConversationResponse get(Jwt jwt, UUID shiftId);

    Page<MessageResponse> messages(Jwt jwt, UUID shiftId, int page, int size);

    MessageResponse send(Jwt jwt, UUID shiftId, SendMessageRequest request);

    AttachmentResponse uploadAttachment(Jwt jwt, UUID shiftId, MultipartFile file);

    MaskedCallResponse requestCall(Jwt jwt, RequestMaskedCallRequest request);

    /** dispatch.assigned: open (or re-assign) the chat of the shift. */
    void open(
            UUID shiftId, UUID bookingId, UUID customerAccountId, UUID caregiverAccountId, Instant start, Instant end);

    /** shift.completed / booking.cancelled: read-only 24 h after the end. */
    void closeAfter(UUID shiftId, Instant shiftEnd);

    /** STOMP SUBSCRIBE to /topic/conversations|visits/{shiftId}: participant or dispatcher/admin. */
    boolean canWatch(UUID accountId, List<String> roles, UUID shiftId);
}
