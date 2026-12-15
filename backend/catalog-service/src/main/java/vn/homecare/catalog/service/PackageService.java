package vn.homecare.catalog.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.catalog.dto.request.UpsertServicePackageRequest;
import vn.homecare.catalog.dto.response.ServicePackageResponse;

public interface PackageService {
    List<ServicePackageResponse> listPackages(UUID careServiceId, boolean includeHidden);

    ServicePackageResponse upsert(UpsertServicePackageRequest request);
}
