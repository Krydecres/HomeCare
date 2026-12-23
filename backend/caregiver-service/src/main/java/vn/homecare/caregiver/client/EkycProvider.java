package vn.homecare.caregiver.client;

import java.time.LocalDate;
import vn.homecare.caregiver.dto.request.EkycRequest;
import vn.homecare.caregiver.dto.response.EkycResultResponse;

public interface EkycProvider {
    EkycResultResponse verify(EkycRequest request, String profileName, LocalDate profileDateOfBirth);
}
