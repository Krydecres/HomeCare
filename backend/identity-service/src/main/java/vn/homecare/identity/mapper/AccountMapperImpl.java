package vn.homecare.identity.mapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.homecare.common.security.PiiMasker;
import vn.homecare.identity.dto.response.AccountResponse;
import vn.homecare.identity.dto.response.AccountSummaryResponse;
import vn.homecare.identity.entity.Account;

@Component
public class AccountMapperImpl implements AccountMapper {
    @Override
    public AccountSummaryResponse toSummary(Account account, List<String> roles) {
        return new AccountSummaryResponse(
                account.getId(),
                account.getDisplayName(),
                PiiMasker.maskPhone(account.getPhone()),
                PiiMasker.maskEmail(account.getEmail()),
                account.getStatus().name(),
                roles,
                null,
                account.getCreatedAt());
    }

    @Override
    public AccountResponse toResponse(
            Account account,
            List<String> roles,
            UUID partnerOrgId,
            Instant deletionScheduledAt,
            Boolean inviteEmailSent) {
        return new AccountResponse(
                account.getId(),
                account.getDisplayName(),
                PiiMasker.maskPhone(account.getPhone()),
                PiiMasker.maskEmail(account.getEmail()),
                account.getStatus().name(),
                roles,
                partnerOrgId,
                account.getCreatedAt(),
                deletionScheduledAt,
                inviteEmailSent);
    }
}
