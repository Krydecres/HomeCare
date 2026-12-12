package vn.homecare.report.controller;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.report.dto.request.AuditLogSearchRequest;
import vn.homecare.report.dto.response.AuditLogResponse;
import vn.homecare.report.service.AuditLogService;

/**
 * API-SV15-004 / 005 (US-13-004, US-14-007). ADMIN reads and exports; there is deliberately no write or delete
 * endpoint: the audit log is append-only.
 */
@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@PreAuthorize("hasRole('ADMIN')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<AuditLogResponse> searchAuditLogs(@ParameterObject @Valid AuditLogSearchRequest request) {
        return auditLogService.search(request);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportAuditLogs(@ParameterObject @Valid AuditLogSearchRequest request) {
        byte[] body = auditLogService.exportCsv(request).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("audit-logs.csv")
                                .build()
                                .toString())
                .body(body);
    }
}
