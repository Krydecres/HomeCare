package vn.homecare.caregiver.dto.response;

import java.util.UUID;

public record EkycResultResponse(
        UUID caregiverId, String result, double score, boolean manualReviewRequired, String nextStep) {}
