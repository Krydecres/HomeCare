package vn.homecare.dispatch.controller;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.dispatch.client.CaregiverAccountClient;
import vn.homecare.dispatch.service.RecurringDispatchService;

@RestController
@RequestMapping("/api/v1/dispatch/recurring-bookings")
@PreAuthorize("hasRole('CAREGIVER')")
public class RecurringDispatchController {
    private final RecurringDispatchService recurringDispatchService;
    private final CaregiverAccountClient caregiverAccountClient;

    public RecurringDispatchController(
            RecurringDispatchService recurringDispatchService, CaregiverAccountClient caregiverAccountClient) {
        this.recurringDispatchService = recurringDispatchService;
        this.caregiverAccountClient = caregiverAccountClient;
    }

    @PostMapping("/{bookingId}/departure")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leaveChain(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID bookingId) {
        String accountId = jwt.getClaimAsString("accountId");
        UUID caregiverId = caregiverAccountClient.getCaregiverId(
                UUID.fromString(accountId == null ? jwt.getSubject() : accountId));
        recurringDispatchService.leaveChain(bookingId, caregiverId);
    }
}
