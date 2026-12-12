package vn.homecare.booking.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.booking.dto.request.CreateQuoteRequest;
import vn.homecare.booking.dto.response.QuoteResponse;
import vn.homecare.booking.service.QuoteService;

/** Price quote calculation endpoint (API-SV08-001, US-05-002). */
@RestController
@RequestMapping("/api/v1/quotes")
public class QuoteController {

    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CUSTOMER', 'DISPATCHER')")
    public QuoteResponse createQuote(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateQuoteRequest request) {
        return quoteService.createQuote(jwt, request);
    }
}
