package vn.homecare.caregiver.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.caregiver.dto.request.CreateInterviewSlotRequest;
import vn.homecare.caregiver.dto.request.RecordInterviewRubricRequest;
import vn.homecare.caregiver.dto.response.InterviewSlotResponse;

public interface InterviewService {
    List<InterviewSlotResponse> openSlots();

    InterviewSlotResponse book(UUID accountId, UUID slotId);

    List<InterviewSlotResponse> queue();

    InterviewSlotResponse createSlot(UUID adminId, CreateInterviewSlotRequest request);

    InterviewSlotResponse record(UUID adminId, UUID interviewId, RecordInterviewRubricRequest request);
}
