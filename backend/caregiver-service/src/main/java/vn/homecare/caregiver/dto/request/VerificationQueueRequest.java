package vn.homecare.caregiver.dto.request;

public record VerificationQueueRequest(String status, String caregiverType, int page, int size) {}
