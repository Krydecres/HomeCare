package vn.homecare.notification.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.notification.dto.request.RequestMaskedCallRequest;
import vn.homecare.notification.dto.response.MaskedCallResponse;
import vn.homecare.notification.service.ConversationService;

/** API-SV12-006 (US-11-004): masked call between the customer and the caregiver of a shift, T−2h → T+2h. */
@RestController
@RequestMapping("/api/v1/masked-calls")
@PreAuthorize("hasAnyRole('CUSTOMER','CAREGIVER')")
public class MaskedCallController {

    private final ConversationService conversationService;

    public MaskedCallController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER','CAREGIVER')")
    public MaskedCallResponse requestMaskedCall(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RequestMaskedCallRequest request) {
        return conversationService.requestCall(jwt, request);
    }
}
