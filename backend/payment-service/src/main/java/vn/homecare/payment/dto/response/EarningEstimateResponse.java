package vn.homecare.payment.dto.response;

/** Read-only estimate for an offered shift; the final earning is calculated on completion. */
public record EarningEstimateResponse(long grossVnd, long commissionVnd, long taxVnd, long netVnd) {}
