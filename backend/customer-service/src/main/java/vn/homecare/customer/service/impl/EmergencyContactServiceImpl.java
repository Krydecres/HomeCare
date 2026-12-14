package vn.homecare.customer.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.customer.dto.request.ReplaceEmergencyContactsRequest;
import vn.homecare.customer.dto.response.EmergencyContactResponse;
import vn.homecare.customer.entity.CareAddress;
import vn.homecare.customer.entity.CareRecipient;
import vn.homecare.customer.entity.EmergencyContact;
import vn.homecare.customer.entity.GuardianRole;
import vn.homecare.customer.mapper.CareAddressMapper;
import vn.homecare.customer.repository.CareAddressRepository;
import vn.homecare.customer.repository.EmergencyContactRepository;
import vn.homecare.customer.service.CareRecipientService;
import vn.homecare.customer.service.EmergencyContactService;

@Service
public class EmergencyContactServiceImpl implements EmergencyContactService {

    private final CareRecipientService careRecipientService;
    private final EmergencyContactRepository emergencyContactRepository;
    private final CareAddressRepository careAddressRepository;
    private final CareAddressMapper careAddressMapper;
    private final AuditEventRecorder auditEventRecorder;

    public EmergencyContactServiceImpl(
            CareRecipientService careRecipientService,
            EmergencyContactRepository emergencyContactRepository,
            CareAddressRepository careAddressRepository,
            CareAddressMapper careAddressMapper,
            AuditEventRecorder auditEventRecorder) {
        this.careRecipientService = careRecipientService;
        this.emergencyContactRepository = emergencyContactRepository;
        this.careAddressRepository = careAddressRepository;
        this.careAddressMapper = careAddressMapper;
        this.auditEventRecorder = auditEventRecorder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmergencyContactResponse> listContacts(Jwt jwt, UUID careRecipientId) {
        careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.VIEWER);
        return emergencyContactRepository.findByCareRecipientIdOrderByPriorityAsc(careRecipientId).stream()
                .map(careAddressMapper::toEmergencyContactResponse)
                .toList();
    }

    @Override
    @Transactional
    public List<EmergencyContactResponse> replaceContacts(
            Jwt jwt, UUID careRecipientId, ReplaceEmergencyContactsRequest request) {
        CareRecipient recipient =
                careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.MANAGER);

        var items = request.contacts();
        if (items == null || items.isEmpty()) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "EMERGENCY_CONTACT_REQUIRED",
                    "Bắt buộc khai báo ít nhất 1 liên hệ khẩn cấp (US-02-004).");
        }
        // US-02-004: lives_alone requires >= 2 emergency contacts, at least 1 in the same province when known.
        if (recipient.isLivesAlone()) {
            if (items.size() < 2) {
                throw new BusinessException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "EMERGENCY_CONTACT_REQUIRED",
                        "Người sống một mình bắt buộc phải có ít nhất 2 liên hệ khẩn cấp (US-02-004).");
            }
            String recipientProvince = careAddressRepository
                    .findFirstByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(careRecipientId)
                    .map(CareAddress::getProvinceCode)
                    .orElse(null);
            if (recipientProvince != null && !recipientProvince.isBlank()) {
                boolean hasSameProvince =
                        items.stream().anyMatch(c -> recipientProvince.equalsIgnoreCase(c.provinceCode()));
                if (!hasSameProvince) {
                    throw new BusinessException(
                            HttpStatus.UNPROCESSABLE_ENTITY,
                            "EMERGENCY_CONTACT_REQUIRED",
                            "Người sống một mình cần ít nhất 1 liên hệ khẩn cấp cùng tỉnh/thành phố (US-02-004).");
                }
            }
        }

        emergencyContactRepository.deleteByCareRecipientId(careRecipientId);
        emergencyContactRepository.flush();

        List<EmergencyContact> savedList = new ArrayList<>();
        for (var item : items) {
            EmergencyContact entity = new EmergencyContact();
            entity.setCareRecipientId(careRecipientId);
            entity.setFullName(item.fullName().trim());
            entity.setRelationship(item.relationship().trim());
            entity.setPhone(item.phone().trim());
            entity.setProvinceCode(item.provinceCode());
            entity.setPriority(item.priority());
            entity.setHasHouseKey(Boolean.TRUE.equals(item.hasHouseKey()));
            savedList.add(entity);
        }
        List<EmergencyContact> saved = emergencyContactRepository.saveAll(savedList);
        auditEventRecorder.record(
                "EMERGENCY_CONTACTS_REPLACED", "CareRecipient", careRecipientId, "count=" + saved.size());
        return saved.stream().map(careAddressMapper::toEmergencyContactResponse).toList();
    }
}
