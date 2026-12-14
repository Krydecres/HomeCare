package vn.homecare.booking.dto.response;

/** Single line item in a detailed booking quote (US-05-002). */
public record QuoteLineItemResponse(String code, String label, long amountVnd, Integer rateBps) {}
