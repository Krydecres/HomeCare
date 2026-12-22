package vn.homecare.caregiver.dto.response;

public record CaregiverTestSummaryResponse(
        String testCode, int version, int questionCount, double passingScore, int timeLimitMinutes) {}
