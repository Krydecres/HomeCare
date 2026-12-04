package vn.homecare.customer.controller;

import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.customer.dto.response.CareContextResponse;
import vn.homecare.customer.service.CareRecipientService;

/**
 * Internal care-context endpoint for booking, dispatch, care-record, incident, and notification services
 * (API-SV05-017). Never routed through api-gateway; requires {@code ROLE_SYSTEM}.
 */
@RestController
@RequestMapping("/internal/v1/care-recipients")
@PreAuthorize("hasRole('SYSTEM')")
public class InternalCareContextController {

    private final CareRecipientService careRecipientService;

    public InternalCareContextController(CareRecipientService careRecipientService) {
        this.careRecipientService = careRecipientService;
    }

    @GetMapping("/{id}/care-context")
    @PreAuthorize("hasRole('SYSTEM')")
    public CareContextResponse getCareContext(@PathVariable UUID id) {
        return careRecipientService.getInternalCareContext(id);
    }
}
