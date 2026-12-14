package vn.homecare.caregiver.dto.response;

import java.util.List;

public record CaregiverTestQuestionResponse(String id, String topicCode, String prompt, List<Option> options) {
    public record Option(String id, String label) {}
}
