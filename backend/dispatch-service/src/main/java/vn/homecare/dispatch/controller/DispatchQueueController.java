package vn.homecare.dispatch.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.dispatch.dto.request.DispatchQueueRequest;
import vn.homecare.dispatch.dto.request.ManualAssignRequest;
import vn.homecare.dispatch.dto.response.AssignmentResponse;
import vn.homecare.dispatch.dto.response.CandidateScoreResponse;
import vn.homecare.dispatch.dto.response.DispatchQueueItemResponse;
import vn.homecare.dispatch.service.ManualDispatchService;

@RestController
@RequestMapping("/api/v1/dispatch-queue")
@PreAuthorize("hasAnyRole('DISPATCHER','ADMIN')")
public class DispatchQueueController {
    private final ManualDispatchService manualDispatchService;

    public DispatchQueueController(ManualDispatchService manualDispatchService) {
        this.manualDispatchService = manualDispatchService;
    }

    @GetMapping
    public PageImpl<DispatchQueueItemResponse> queue(@ModelAttribute DispatchQueueRequest request) {
        int page = Math.max(0, request.page()), size = Math.min(Math.max(request.size(), 1), 100);
        List<DispatchQueueItemResponse> items = manualDispatchService.queue(request);
        return new PageImpl<>(items, PageRequest.of(page, size), items.size());
    }

    @GetMapping("/{shiftId}/candidates")
    public List<CandidateScoreResponse> candidates(@PathVariable UUID shiftId) {
        return manualDispatchService.candidates(shiftId);
    }

    @PostMapping("/{shiftId}/assignment")
    public AssignmentResponse assign(
            @PathVariable UUID shiftId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ManualAssignRequest request) {
        String id = jwt.getClaimAsString("accountId");
        return manualDispatchService.assign(shiftId, UUID.fromString(id == null ? jwt.getSubject() : id), request);
    }
}
