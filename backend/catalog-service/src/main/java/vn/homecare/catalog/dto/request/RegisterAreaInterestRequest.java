package vn.homecare.catalog.dto.request;

import jakarta.validation.constraints.Size;

/** Customer interest registration for COMING_SOON areas (US-04-004). */
public record RegisterAreaInterestRequest(
        @Size(max = 30) String careServiceCode,
        @Size(max = 255) String note) {}
