package vn.homecare.payment.controller;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.payment.dto.request.EarningSearchRequest;
import vn.homecare.payment.dto.response.EarningLineResponse;
import vn.homecare.payment.dto.response.WalletResponse;
import vn.homecare.payment.service.EarningService;
import vn.homecare.payment.service.WalletService;

/** Caregiver wallet balance and per-shift earnings breakdown (API-SV11-008, API-SV11-009, US-10-004). */
@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

    private final WalletService walletService;
    private final EarningService earningService;

    public WalletController(WalletService walletService, EarningService earningService) {
        this.walletService = walletService;
        this.earningService = earningService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CAREGIVER')")
    public WalletResponse getMyWallet(@AuthenticationPrincipal Jwt jwt) {
        return walletService.getMyWallet(jwt);
    }

    @GetMapping("/me/earnings")
    @PreAuthorize("hasRole('CAREGIVER')")
    public Page<EarningLineResponse> listMyEarnings(
            @AuthenticationPrincipal Jwt jwt, @Valid EarningSearchRequest request) {
        return earningService.listMyEarnings(jwt, request);
    }
}
