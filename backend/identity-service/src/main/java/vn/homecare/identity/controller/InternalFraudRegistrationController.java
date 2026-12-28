package vn.homecare.identity.controller;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.identity.service.AccountService;

/** Restricted to caregiver-service after an admin records a suspected forged medical license. */
@RestController
@RequestMapping("/internal/v1/accounts")
public class InternalFraudRegistrationController {
    private final AccountService accountService;

    public InternalFraudRegistrationController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/{id}/fraud-registration-block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'caregiver-service'")
    public void block(@PathVariable UUID id) {
        accountService.blockFraudRegistration(id);
    }
}
