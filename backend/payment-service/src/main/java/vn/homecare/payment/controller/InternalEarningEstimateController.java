package vn.homecare.payment.controller;

import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.payment.dto.response.EarningEstimateResponse;
import vn.homecare.payment.service.RevenueSplitService;

@RestController
@RequestMapping("/internal/v1/earnings")
@PreAuthorize("hasRole('SYSTEM')")
public class InternalEarningEstimateController {
    private final RevenueSplitService revenueSplitService;

    public InternalEarningEstimateController(RevenueSplitService revenueSplitService) {
        this.revenueSplitService = revenueSplitService;
    }

    @GetMapping("/estimate")
    public EarningEstimateResponse estimate(@RequestParam long grossVnd, @RequestParam UUID caregiverId) {
        return revenueSplitService.estimate(grossVnd, caregiverId);
    }
}
