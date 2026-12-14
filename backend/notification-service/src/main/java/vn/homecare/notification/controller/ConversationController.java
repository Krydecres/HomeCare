package vn.homecare.notification.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.homecare.notification.dto.request.SendMessageRequest;
import vn.homecare.notification.dto.response.AttachmentResponse;
import vn.homecare.notification.dto.response.ConversationResponse;
import vn.homecare.notification.dto.response.MessageResponse;
import vn.homecare.notification.service.ConversationService;

/**
 * Chat of a shift (API-SV12-004, 005, 011, 013 – US-11-003). Reading: participants, or DISPATCHER/ADMIN handling a
 * dispute (audited). Writing: only the customer and caregiver of the shift.
 */
@RestController
@Validated
@RequestMapping("/api/v1/conversations/{shiftId}")
public class ConversationController {

    static final String READERS = "hasAnyRole('CUSTOMER','CAREGIVER','DISPATCHER','ADMIN')";
    static final String WRITERS = "hasAnyRole('CUSTOMER','CAREGIVER')";

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping
    @PreAuthorize(READERS)
    public ConversationResponse getConversation(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID shiftId) {
        return conversationService.get(jwt, shiftId);
    }

    @GetMapping("/messages")
    @PreAuthorize(READERS)
    public Page<MessageResponse> listMessages(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID shiftId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "30") @Min(1) @Max(100) int size) {
        return conversationService.messages(jwt, shiftId, page, size);
    }

    @PostMapping("/messages")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(WRITERS)
    public MessageResponse sendMessage(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID shiftId,
            @Valid @RequestBody SendMessageRequest request) {
        return conversationService.send(jwt, shiftId, request);
    }

    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(WRITERS)
    public AttachmentResponse uploadAttachment(
            @AuthenticationPrincipal Jwt jwt, @PathVariable UUID shiftId, @RequestPart("file") MultipartFile file) {
        return conversationService.uploadAttachment(jwt, shiftId, file);
    }
}
