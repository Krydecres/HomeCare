package vn.homecare.catalog.service;

import java.util.List;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.catalog.dto.request.RegisterAreaInterestRequest;
import vn.homecare.catalog.dto.request.UpsertServiceAreaRequest;
import vn.homecare.catalog.dto.response.AreaInterestResponse;
import vn.homecare.catalog.dto.response.ServiceAreaResponse;

public interface ServiceAreaService {
    List<ServiceAreaResponse> listAreas();

    ServiceAreaResponse getByWardCode(String wardCode);

    ServiceAreaResponse upsertArea(String wardCode, UpsertServiceAreaRequest request);

    AreaInterestResponse registerInterest(String wardCode, Jwt jwt, RegisterAreaInterestRequest request);
}
