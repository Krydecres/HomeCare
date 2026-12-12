package vn.homecare.payment.controller;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.payment.dto.request.UpdateBankAccountRequest;
import vn.homecare.payment.dto.response.BankAccountResponse;
import vn.homecare.payment.service.BankAccountService;

/** Caregiver payout bank account registration/update with OTP step-up & eKYC name check (API-SV11-010, US-10-005). */
@RestController
@RequestMapping("/api/v1/bank-accounts")
public class BankAccountController {

    private final BankAccountService bankAccountService;

    public BankAccountController(BankAccountService bankAccountService) {
        this.bankAccountService = bankAccountService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CAREGIVER')")
    public BankAccountResponse getMyBankAccount(@AuthenticationPrincipal Jwt jwt) {
        return bankAccountService.getMyBankAccount(jwt);
    }

    @PutMapping("/me")
    @PreAuthorize("hasRole('CAREGIVER')")
    public BankAccountResponse updateMyBankAccount(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateBankAccountRequest request) {
        return bankAccountService.updateMyBankAccount(jwt, request);
    }
}
