package vn.homecare.notification.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.notification.dto.request.CreateBroadcastRequest;
import vn.homecare.notification.dto.response.BroadcastResponse;
import vn.homecare.notification.service.BroadcastService;

/** API-SV12-009 / 015 (US-13-007): ADMIN only. */
@RestController
@Validated
@RequestMapping("/api/v1/admin/broadcasts")
@PreAuthorize("hasRole('ADMIN')")
public class BroadcastController {

    private final BroadcastService broadcastService;

    public BroadcastController(BroadcastService broadcastService) {
        this.broadcastService = broadcastService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public BroadcastResponse createBroadcast(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateBroadcastRequest request) {
        return broadcastService.create(jwt, request);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<BroadcastResponse> listBroadcasts(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return broadcastService.list(page, size);
    }
}
