package vn.homecare.review.dto.request;

/** Query filter for listing complaints (API-SV13-004, US-12-004). */
public record ComplaintSearchRequest(String status, String category) {}
