package vn.homecare.customer.service.impl;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.customer.dto.request.SetCaregiverPreferenceRequest;
import vn.homecare.customer.dto.response.CaregiverPreferenceResponse;
import vn.homecare.customer.entity.CaregiverPreference;
import vn.homecare.customer.entity.CaregiverPreferenceType;
import vn.homecare.customer.entity.Customer;
import vn.homecare.customer.mapper.CustomerMapper;
import vn.homecare.customer.repository.CaregiverPreferenceRepository;
import vn.homecare.customer.service.CaregiverPreferenceService;
import vn.homecare.customer.service.CustomerService;

@Service
public class CaregiverPreferenceServiceImpl implements CaregiverPreferenceService {

    private final CustomerService customerService;
    private final CaregiverPreferenceRepository caregiverPreferenceRepository;
    private final CustomerMapper customerMapper;
    private final AuditEventRecorder auditEventRecorder;

    public CaregiverPreferenceServiceImpl(
            CustomerService customerService,
            CaregiverPreferenceRepository caregiverPreferenceRepository,
            CustomerMapper customerMapper,
            AuditEventRecorder auditEventRecorder) {
        this.customerService = customerService;
        this.caregiverPreferenceRepository = caregiverPreferenceRepository;
        this.customerMapper = customerMapper;
        this.auditEventRecorder = auditEventRecorder;
    }

    @Override
    @Transactional
    public List<CaregiverPreferenceResponse> listMyPreferences(Jwt jwt) {
        Customer customer = customerService.ensureCustomer(jwt);
        return caregiverPreferenceRepository.findByCustomerIdOrderByUpdatedAtDesc(customer.getId()).stream()
                .map(customerMapper::toPreferenceResponse)
                .toList();
    }

    @Override
    @Transactional
    public CaregiverPreferenceResponse setPreference(Jwt jwt, UUID caregiverId, SetCaregiverPreferenceRequest request) {
        Customer customer = customerService.ensureCustomer(jwt);
        CaregiverPreference pref = caregiverPreferenceRepository
                .findByCustomerIdAndCaregiverId(customer.getId(), caregiverId)
                .orElseGet(CaregiverPreference::new);
        pref.setCustomerId(customer.getId());
        pref.setCaregiverId(caregiverId);
        pref.setCareRecipientId(request.careRecipientId());
        pref.setPreference(CaregiverPreferenceType.valueOf(request.preference()));
        pref.setReason(request.reason());
        CaregiverPreference saved = caregiverPreferenceRepository.save(pref);
        // US-02-009: Caregiver is NEVER notified of being blocked.
        auditEventRecorder.record(
                "CAREGIVER_PREFERENCE_SET",
                "Customer",
                customer.getId(),
                saved.getPreference().name());
        return customerMapper.toPreferenceResponse(saved);
    }

    @Override
    @Transactional
    public void removePreference(Jwt jwt, UUID caregiverId) {
        Customer customer = customerService.ensureCustomer(jwt);
        caregiverPreferenceRepository.deleteByCustomerIdAndCaregiverId(customer.getId(), caregiverId);
        auditEventRecorder.record("CAREGIVER_PREFERENCE_REMOVED", "Customer", customer.getId(), caregiverId.toString());
    }
}
