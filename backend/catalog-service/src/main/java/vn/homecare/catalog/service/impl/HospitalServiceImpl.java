package vn.homecare.catalog.service.impl;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.catalog.dto.request.UpsertHospitalRequest;
import vn.homecare.catalog.dto.response.HospitalResponse;
import vn.homecare.catalog.entity.Hospital;
import vn.homecare.catalog.mapper.HospitalMapper;
import vn.homecare.catalog.repository.HospitalRepository;
import vn.homecare.catalog.service.HospitalService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

@Service
public class HospitalServiceImpl implements HospitalService {

    private final HospitalRepository hospitalRepository;
    private final HospitalMapper hospitalMapper;
    private final AuditEventRecorder auditEventRecorder;

    public HospitalServiceImpl(
            HospitalRepository hospitalRepository,
            HospitalMapper hospitalMapper,
            AuditEventRecorder auditEventRecorder) {
        this.hospitalRepository = hospitalRepository;
        this.hospitalMapper = hospitalMapper;
        this.auditEventRecorder = auditEventRecorder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<HospitalResponse> listHospitals(String wardCode, boolean includeHidden) {
        List<Hospital> hospitals;
        if (wardCode != null && !wardCode.isBlank()) {
            hospitals = hospitalRepository.findByWardCodeAndVisibleTrueOrderByNameAsc(
                    wardCode.trim().toUpperCase());
        } else {
            hospitals = includeHidden
                    ? hospitalRepository.findAllByOrderByNameAsc()
                    : hospitalRepository.findByVisibleTrueOrderByNameAsc();
        }
        return hospitals.stream().map(hospitalMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HospitalResponse getHospital(UUID id) {
        Hospital hospital = hospitalRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND, "HOSPITAL_NOT_FOUND", "Không tìm thấy bệnh viện trong danh mục."));
        return hospitalMapper.toResponse(hospital);
    }

    @Override
    @Transactional
    public HospitalResponse upsert(UpsertHospitalRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        Hospital hospital = request.id() != null
                ? hospitalRepository
                        .findById(request.id())
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND, "HOSPITAL_NOT_FOUND", "Không tìm thấy bệnh viện."))
                : hospitalRepository.findByCode(normalizedCode).orElseGet(Hospital::new);

        hospital.setCode(normalizedCode);
        hospital.setName(request.name().trim());
        hospital.setWardCode(request.wardCode().trim().toUpperCase());
        hospital.setAddress(request.address().trim());
        hospital.setLatitude(request.latitude());
        hospital.setLongitude(request.longitude());
        hospital.setGeofenceRadiusMeters(request.geofenceRadiusMeters());
        hospital.setGeofenceGeojson(request.geofenceGeojson());
        hospital.setVisitingHours(request.visitingHours());
        hospital.setNotes(request.notes());
        hospital.setVisible(request.visible());

        Hospital saved = hospitalRepository.save(hospital);
        auditEventRecorder.record("HOSPITAL_UPSERTED", "Hospital", saved.getId(), saved.getCode());
        return hospitalMapper.toResponse(saved);
    }
}
