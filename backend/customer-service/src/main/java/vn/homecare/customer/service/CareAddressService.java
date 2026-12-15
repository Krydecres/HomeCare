package vn.homecare.customer.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.customer.dto.request.CreateCareAddressRequest;
import vn.homecare.customer.dto.request.UpdateCareAddressRequest;
import vn.homecare.customer.dto.response.CareAddressResponse;

public interface CareAddressService {
    List<CareAddressResponse> listAddresses(Jwt jwt, UUID careRecipientId);

    CareAddressResponse createAddress(Jwt jwt, UUID careRecipientId, CreateCareAddressRequest request);

    CareAddressResponse updateAddress(Jwt jwt, UUID careRecipientId, UUID addressId, UpdateCareAddressRequest request);
}
