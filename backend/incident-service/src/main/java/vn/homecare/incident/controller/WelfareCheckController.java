package vn.homecare.incident.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.homecare.incident.dto.request.StartWelfareCheckRequest;
import vn.homecare.incident.dto.response.WelfareCheckResponse;
import vn.homecare.incident.service.WelfareCheckService;

/** Kiểm tra an toàn (API-SV14-008). */
@RestController
@RequestMapping("/api/v1/welfare-checks")
@PreAuthorize("hasAnyRole('DISPATCHER')")
public class WelfareCheckController {

    private final WelfareCheckService welfareCheckService;

    public WelfareCheckController(WelfareCheckService welfareCheckService) {
        this.welfareCheckService = welfareCheckService;
    }

    @PostMapping
    @PreAuthorize("hasRole('DISPATCHER')")
    public ResponseEntity<WelfareCheckResponse> start(@RequestBody StartWelfareCheckRequest request) {
        return ResponseEntity.ok(welfareCheckService.startWelfareCheck(request));
    }
}
