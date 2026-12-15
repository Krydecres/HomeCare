package vn.homecare.customer.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.OutboxEventRecorder;
import vn.homecare.customer.client.CatalogAreaView;
import vn.homecare.customer.client.CatalogHospitalView;
import vn.homecare.customer.client.CatalogLookupClient;
import vn.homecare.customer.dto.request.CreateCareAddressRequest;
import vn.homecare.customer.dto.request.UpdateCareAddressRequest;
import vn.homecare.customer.dto.response.CareAddressResponse;
import vn.homecare.customer.entity.CareAddress;
import vn.homecare.customer.entity.CareRecipient;
import vn.homecare.customer.entity.Customer;
import vn.homecare.customer.entity.GuardianRole;
import vn.homecare.customer.entity.LocationType;
import vn.homecare.customer.event.CareRecipientUpdatedEvent;
import vn.homecare.customer.mapper.CareAddressMapper;
import vn.homecare.customer.repository.CareAddressRepository;
import vn.homecare.customer.repository.CustomerRepository;
import vn.homecare.customer.service.CareAddressService;
import vn.homecare.customer.service.CareRecipientService;

@Service
public class CareAddressServiceImpl implements CareAddressService {

    private final CareRecipientService careRecipientService;
    private final CareAddressRepository careAddressRepository;
    private final CustomerRepository customerRepository;
    private final CatalogLookupClient catalogLookupClient;
    private final CareAddressMapper careAddressMapper;
    private final OutboxEventRecorder outboxEventRecorder;
    private final AuditEventRecorder auditEventRecorder;
    private final Clock clock;

    public CareAddressServiceImpl(
            CareRecipientService careRecipientService,
            CareAddressRepository careAddressRepository,
            CustomerRepository customerRepository,
            CatalogLookupClient catalogLookupClient,
            CareAddressMapper careAddressMapper,
            OutboxEventRecorder outboxEventRecorder,
            AuditEventRecorder auditEventRecorder,
            Clock clock) {
        this.careRecipientService = careRecipientService;
        this.careAddressRepository = careAddressRepository;
        this.customerRepository = customerRepository;
        this.catalogLookupClient = catalogLookupClient;
        this.careAddressMapper = careAddressMapper;
        this.outboxEventRecorder = outboxEventRecorder;
        this.auditEventRecorder = auditEventRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CareAddressResponse> listAddresses(Jwt jwt, UUID careRecipientId) {
        careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.VIEWER);
        return careAddressRepository
                .findByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(careRecipientId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CareAddressResponse createAddress(Jwt jwt, UUID careRecipientId, CreateCareAddressRequest request) {
        CareRecipient recipient =
                careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.MANAGER);
        CareAddress address = new CareAddress();
        address.setCareRecipientId(careRecipientId);
        applyAddressFields(
                address,
                request.locationType(),
                request.provinceCode(),
                request.provinceName(),
                request.wardCode(),
                request.wardName(),
                request.addressLine(),
                request.latitude(),
                request.longitude(),
                request.entranceNotes(),
                request.hasPets(),
                request.hasIndoorCamera(),
                request.hasCohabitants(),
                request.hospitalId(),
                request.department(),
                request.floor(),
                request.room(),
                request.bed(),
                request.accessNotes(),
                request.requiresWardRegistration(),
                request.defaultAddress(),
                careAddressRepository
                        .findByCareRecipientIdOrderByDefaultAddressDescCreatedAtAsc(careRecipientId)
                        .isEmpty());

        CareAddress saved = careAddressRepository.save(address);
        emitUpdate(recipient, saved.getWardCode(), "ADDRESS_ADDED");
        auditEventRecorder.record(
                "CARE_ADDRESS_CREATED",
                "CareRecipient",
                careRecipientId,
                saved.getLocationType().name());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public CareAddressResponse updateAddress(
            Jwt jwt, UUID careRecipientId, UUID addressId, UpdateCareAddressRequest request) {
        CareRecipient recipient =
                careRecipientService.requireManagedRecipient(jwt, careRecipientId, GuardianRole.MANAGER);
        CareAddress address = careAddressRepository
                .findByIdAndCareRecipientId(addressId, careRecipientId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "CARE_ADDRESS_NOT_FOUND", "Không tìm thấy địa chỉ chăm sóc."));

        boolean hospitalBedMoved = address.getLocationType() == LocationType.HOSPITAL
                && (!Objects.equals(address.getDepartment(), request.department())
                        || !Objects.equals(address.getRoom(), request.room())
                        || !Objects.equals(address.getBed(), request.bed()));

        applyAddressFields(
                address,
                request.locationType(),
                request.provinceCode(),
                request.provinceName(),
                request.wardCode(),
                request.wardName(),
                request.addressLine(),
                request.latitude(),
                request.longitude(),
                request.entranceNotes(),
                request.hasPets(),
                request.hasIndoorCamera(),
                request.hasCohabitants(),
                request.hospitalId(),
                request.department(),
                request.floor(),
                request.room(),
                request.bed(),
                request.accessNotes(),
                request.requiresWardRegistration(),
                request.defaultAddress(),
                address.isDefaultAddress());

        CareAddress saved = careAddressRepository.save(address);
        // US-02-012: hospital ward/bed transfer notifies active shift caregiver via care-recipient.updated
        emitUpdate(recipient, saved.getWardCode(), hospitalBedMoved ? "HOSPITAL_BED_MOVED" : "ADDRESS_UPDATED");
        auditEventRecorder.record(
                "CARE_ADDRESS_UPDATED",
                "CareRecipient",
                careRecipientId,
                saved.getLocationType().name());
        return toResponse(saved);
    }

    private void applyAddressFields(
            CareAddress address,
            String locationTypeStr,
            String provinceCode,
            String provinceName,
            String wardCode,
            String wardName,
            String addressLine,
            Double latitude,
            Double longitude,
            String entranceNotes,
            Boolean hasPets,
            Boolean hasIndoorCamera,
            Boolean hasCohabitants,
            UUID hospitalId,
            String department,
            String floor,
            String room,
            String bed,
            String accessNotes,
            Boolean requiresWardRegistration,
            Boolean defaultAddress,
            boolean fallbackDefault) {
        LocationType locType = LocationType.valueOf(locationTypeStr);
        String normalizedWard = wardCode.trim().toUpperCase();

        if (locType == LocationType.HOSPITAL) {
            if (hospitalId == null) {
                throw new BusinessException(
                        HttpStatus.NOT_FOUND, "HOSPITAL_NOT_FOUND", "Vui lòng chọn bệnh viện từ danh mục (US-02-012).");
            }
            CatalogHospitalView hospital = lookupHospitalOrThrow(hospitalId);
            address.setHospitalId(hospital.id());
            address.setHospitalName(hospital.name());
            address.setLatitude(hospital.latitude());
            address.setLongitude(hospital.longitude());
            normalizedWard = hospital.wardCode() != null ? hospital.wardCode() : normalizedWard;
        } else {
            address.setHospitalId(null);
            address.setHospitalName(null);
            address.setLatitude(latitude);
            address.setLongitude(longitude);
        }

        boolean areaActive = checkAreaActive(normalizedWard);

        address.setLocationType(locType);
        address.setProvinceCode(provinceCode);
        address.setProvinceName(provinceName);
        address.setWardCode(normalizedWard);
        address.setWardName(wardName);
        address.setAddressLine(addressLine);
        address.setEntranceNotes(entranceNotes);
        address.setHasPets(Boolean.TRUE.equals(hasPets));
        address.setHasIndoorCamera(Boolean.TRUE.equals(hasIndoorCamera));
        address.setHasCohabitants(hasCohabitants == null || hasCohabitants);
        address.setDepartment(department);
        address.setFloor(floor);
        address.setRoom(room);
        address.setBed(bed);
        address.setAccessNotes(accessNotes);
        address.setRequiresWardRegistration(Boolean.TRUE.equals(requiresWardRegistration));
        address.setServiceAreaActive(areaActive);
        address.setDefaultAddress(defaultAddress != null ? defaultAddress : fallbackDefault);
    }

    private CatalogHospitalView lookupHospitalOrThrow(UUID hospitalId) {
        try {
            CatalogHospitalView view = catalogLookupClient.getHospital(hospitalId);
            if (view == null || !view.visible()) {
                throw new BusinessException(
                        HttpStatus.NOT_FOUND, "HOSPITAL_NOT_FOUND", "Bệnh viện không tồn tại hoặc đang tạm ẩn.");
            }
            return view;
        } catch (RestClientResponseException ex) {
            throw new BusinessException(
                    HttpStatus.NOT_FOUND, "HOSPITAL_NOT_FOUND", "Không tìm thấy bệnh viện trong danh mục.");
        }
    }

    private boolean checkAreaActive(String wardCode) {
        try {
            CatalogAreaView area = catalogLookupClient.getServiceArea(wardCode);
            return area != null && "ACTIVE".equalsIgnoreCase(area.status());
        } catch (Exception ex) {
            return false;
        }
    }

    private void emitUpdate(CareRecipient recipient, String wardCode, String changeType) {
        Customer owner =
                customerRepository.findById(recipient.getOwnerCustomerId()).orElseThrow();
        outboxEventRecorder.record(
                "CareRecipient",
                recipient.getId(),
                "care-recipient.updated",
                new CareRecipientUpdatedEvent(
                        recipient.getId(),
                        owner.getAccountId(),
                        wardCode,
                        changeType,
                        recipient.isLivesAlone(),
                        recipient.getDependencyLevel().name(),
                        Instant.now(clock)));
    }

    private CareAddressResponse toResponse(CareAddress address) {
        String warning = address.isServiceAreaActive()
                ? null
                : "Địa chỉ nằm ngoài khu vực đang phục vụ (ADDRESS_OUT_OF_SERVICE_AREA); hồ sơ vẫn được lưu nhưng chưa thể đặt lịch.";
        return careAddressMapper.toResponse(address, warning);
    }
}
