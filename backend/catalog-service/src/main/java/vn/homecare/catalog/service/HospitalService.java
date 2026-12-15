package vn.homecare.catalog.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.catalog.dto.request.UpsertHospitalRequest;
import vn.homecare.catalog.dto.response.HospitalResponse;

public interface HospitalService {
    List<HospitalResponse> listHospitals(String wardCode, boolean includeHidden);

    HospitalResponse getHospital(UUID id);

    HospitalResponse upsert(UpsertHospitalRequest request);
}
