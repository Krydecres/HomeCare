package vn.homecare.payment.service;

import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.request.UpdateBankAccountRequest;
import vn.homecare.payment.dto.response.BankAccountResponse;

/** Caregiver bank account management with eKYC name matching and 24h payout lock (US-10-005, API-SV11-010). */
public interface BankAccountService {

    BankAccountResponse getMyBankAccount(Jwt jwt);

    BankAccountResponse updateMyBankAccount(Jwt jwt, UpdateBankAccountRequest request);
}
