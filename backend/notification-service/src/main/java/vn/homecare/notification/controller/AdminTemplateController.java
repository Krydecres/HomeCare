package vn.homecare.notification.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.notification.dto.request.UpsertNotificationTemplateRequest;
import vn.homecare.notification.dto.response.NotificationTemplateResponse;
import vn.homecare.notification.service.TemplateService;

/** API-SV12-007 / 008 (US-11-005): ADMIN manages versioned templates, preview before saving. */
@RestController
@Validated
@RequestMapping("/api/v1/admin/notification-templates")
@PreAuthorize("hasRole('ADMIN')")
public class AdminTemplateController {

    private final TemplateService templateService;

    public AdminTemplateController(TemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<NotificationTemplateResponse> listTemplates() {
        return templateService.latest();
    }

    @PutMapping("/{code}")
    @PreAuthorize("hasRole('ADMIN')")
    public NotificationTemplateResponse upsertTemplate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Pattern(regexp = "[A-Z_]{2,50}") String code,
            @Valid @RequestBody UpsertNotificationTemplateRequest request) {
        return templateService.upsert(jwt, code, request);
    }
}
