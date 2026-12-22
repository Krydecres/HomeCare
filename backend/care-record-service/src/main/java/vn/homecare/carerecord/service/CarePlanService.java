package vn.homecare.carerecord.service;

import java.util.UUID;
import vn.homecare.carerecord.dto.request.UpsertCarePlanRequest;
import vn.homecare.carerecord.dto.response.CarePlanResponse;

/** Kế hoạch chăm sóc (API-SV10-001, API-SV10-002, API-SV10-003). */
public interface CarePlanService {

    CarePlanResponse getCarePlan(UUID careRecipientId);

    CarePlanResponse upsertCarePlan(UUID careRecipientId, UpsertCarePlanRequest request);

    vn.homecare.carerecord.dto.response.CarePlanProposalResponse proposeChange(
            UUID careRecipientId, vn.homecare.carerecord.dto.request.ProposeCarePlanChangeRequest request);
}
