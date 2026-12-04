package vn.homecare.customer.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.customer.dto.request.UpdateCustomerProfileRequest;
import vn.homecare.customer.dto.response.CustomerProfileResponse;
import vn.homecare.customer.entity.Customer;

public interface CustomerService {
    Customer ensureCustomer(Jwt jwt);

    Customer registerFromEvent(UUID accountId, String displayName, String phone);

    void markDeletedFromEvent(UUID accountId);

    CustomerProfileResponse getMyProfile(Jwt jwt);

    CustomerProfileResponse updateMyProfile(Jwt jwt, UpdateCustomerProfileRequest request);
}
