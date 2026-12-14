package vn.homecare.caregiver.controller;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.caregiver.dto.response.PartnerOrgOptionResponse;
import vn.homecare.caregiver.service.PartnerOrganizationService;
@RestController
public class PartnerOrgController {
    private final PartnerOrganizationService service;
    public PartnerOrgController(PartnerOrganizationService service) { this.service = service; }
    @GetMapping("/api/v1/partner-orgs/active")
    @PreAuthorize("permitAll()")
    public List<PartnerOrgOptionResponse> activeOptions() { return service.activeOptions(); }
    @GetMapping("/internal/v1/partner-orgs/{id}")
    @PreAuthorize("hasRole('SYSTEM') and authentication.token.getClaimAsString('azp') == 'identity-service'")
    public Map<String, Object> internalStatus(@PathVariable UUID id) { return service.internalStatus(id); }
}
