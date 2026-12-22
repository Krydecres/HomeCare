package vn.homecare.caregiver.service;

import java.util.UUID;
import vn.homecare.caregiver.dto.request.DecideCaregiverAppealRequest;
import vn.homecare.caregiver.dto.request.SubmitCaregiverAppealRequest;
import vn.homecare.caregiver.dto.response.CaregiverAppealResponse;

public interface CaregiverAppealService {
    CaregiverAppealResponse submit(UUID accountId, SubmitCaregiverAppealRequest request);

    CaregiverAppealResponse decide(UUID appealId, UUID adminId, DecideCaregiverAppealRequest request);
}
