package vn.homecare.customer.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.customer.dto.request.UpdateCustomerProfileRequest;
import vn.homecare.customer.dto.response.CustomerProfileResponse;
import vn.homecare.customer.entity.Customer;
import vn.homecare.customer.mapper.CustomerMapper;
import vn.homecare.customer.repository.CustomerRepository;
import vn.homecare.customer.security.CustomerActorResolver;
import vn.homecare.customer.service.CustomerService;

@Service
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public CustomerServiceImpl(
            CustomerRepository customerRepository,
            CustomerMapper customerMapper,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.customerRepository = customerRepository;
        this.customerMapper = customerMapper;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Customer ensureCustomer(Jwt jwt) {
        UUID accountId = CustomerActorResolver.accountId(jwt);
        return customerRepository.findByAccountIdAndDeletedAtIsNull(accountId).orElseGet(() -> {
            Customer created = new Customer();
            created.setAccountId(accountId);
            created.setFullName(CustomerActorResolver.displayNameOrFallback(jwt));
            created.setPreferredLanguage("Tiếng Việt");
            return customerRepository.save(created);
        });
    }

    @Override
    @Transactional
    public Customer registerFromEvent(UUID accountId, String displayName, String phone) {
        return customerRepository.findByAccountId(accountId).orElseGet(() -> {
            Customer created = new Customer();
            created.setAccountId(accountId);
            created.setFullName(displayName == null || displayName.isBlank() ? "Khách hàng HomeCare" : displayName);
            created.setPhone(phone);
            created.setPreferredLanguage("Tiếng Việt");
            return customerRepository.save(created);
        });
    }

    @Override
    @Transactional
    public void markDeletedFromEvent(UUID accountId) {
        customerRepository.findByAccountId(accountId).ifPresent(customer -> {
            customer.setFullName("Tài khoản đã ẩn danh");
            customer.setPhone(null);
            customer.setDateOfBirth(null);
            customer.setDeletedAt(Instant.now(clock));
            customerRepository.save(customer);
        });
    }

    @Override
    @Transactional
    public CustomerProfileResponse getMyProfile(Jwt jwt) {
        Customer customer = ensureCustomer(jwt);
        return customerMapper.toProfileResponse(customer);
    }

    @Override
    @Transactional
    public CustomerProfileResponse updateMyProfile(Jwt jwt, UpdateCustomerProfileRequest request) {
        Customer customer = ensureCustomer(jwt);
        customer.setFullName(request.fullName().trim());
        customer.setDateOfBirth(request.dateOfBirth());
        if (request.phone() != null && !request.phone().isBlank()) {
            customer.setPhone(request.phone().trim());
        }
        if (request.preferredLanguage() != null && !request.preferredLanguage().isBlank()) {
            customer.setPreferredLanguage(request.preferredLanguage().trim());
        }
        Customer saved = customerRepository.save(customer);
        auditEventRecorder.record("CUSTOMER_PROFILE_UPDATED", "Customer", saved.getId(), null);
        return customerMapper.toProfileResponse(saved);
    }
}
