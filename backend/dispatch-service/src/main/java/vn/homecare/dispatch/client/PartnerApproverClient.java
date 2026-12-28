package vn.homecare.dispatch.client;

import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/internal/v1/partners")
public interface PartnerApproverClient {
    @GetExchange("/{partnerOrgId}/approver-accounts")
    List<UUID> approverAccountIds(@PathVariable UUID partnerOrgId);
}
