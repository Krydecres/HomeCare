package vn.homecare.catalog.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.catalog.dto.request.ServiceSearchRequest;
import vn.homecare.catalog.dto.request.UpsertCareServiceRequest;
import vn.homecare.catalog.dto.response.CareServiceDetailResponse;
import vn.homecare.catalog.dto.response.CareServiceSummaryResponse;
import vn.homecare.catalog.dto.response.ServiceRequirementResponse;

public interface CareServiceCatalogService {
    List<CareServiceSummaryResponse> listVisible(ServiceSearchRequest filter);

    List<CareServiceSummaryResponse> listAllForAdmin();

    CareServiceDetailResponse getDetail(UUID id, boolean includeHidden);

    CareServiceDetailResponse create(UpsertCareServiceRequest request);

    CareServiceDetailResponse update(UUID id, UpsertCareServiceRequest request);

    ServiceRequirementResponse getRequirements(UUID id);
}
