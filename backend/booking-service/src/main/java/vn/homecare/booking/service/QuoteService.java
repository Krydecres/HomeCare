package vn.homecare.booking.service;

import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.request.CreateQuoteRequest;
import vn.homecare.booking.dto.response.QuoteResponse;

/** Quote calculation and 15-minute price locking (US-05-002, API-SV08-001). */
public interface QuoteService {

    QuoteResponse createQuote(Jwt jwt, CreateQuoteRequest request);
}
