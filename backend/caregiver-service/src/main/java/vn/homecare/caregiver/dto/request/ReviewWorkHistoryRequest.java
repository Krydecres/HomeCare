package vn.homecare.caregiver.dto.request;

/** Fixed reference call questionnaire for US-03-005. */
public record ReviewWorkHistoryRequest(
        String result, Boolean evidenceValid, ReferenceCall firstReference, ReferenceCall secondReference) {
    public record ReferenceCall(
            String outcome,
            Boolean employmentDatesConfirmed,
            Boolean positionConfirmed,
            Boolean dutiesConfirmed,
            Boolean wouldRehire) {}
}
