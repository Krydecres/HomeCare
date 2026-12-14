package vn.homecare.carerecord.mapper;

import org.springframework.stereotype.Component;
import vn.homecare.carerecord.dto.request.RecordMedicationRequest;
import vn.homecare.carerecord.dto.response.MedicationLogResponse;
import vn.homecare.carerecord.entity.MedicationLog;
import vn.homecare.carerecord.entity.MedicationRoute;

/** Manual mapper for MedicationLog. */
@Component
public class MedicationLogMapperImpl implements MedicationLogMapper {

    @Override
    public MedicationLogResponse toResponse(MedicationLog entity) {
        return new MedicationLogResponse(
                entity.getId(),
                entity.getVisit().getId(),
                entity.getPrescriptionId(),
                entity.getMedicationNameEnc(),
                entity.getDoseEnc(),
                entity.getRoute().name(),
                entity.getGivenAt(),
                entity.getLotNumber());
    }

    @Override
    public MedicationLog toEntity(RecordMedicationRequest request) {
        return new MedicationLog(
                null,
                null,
                request.prescriptionId(),
                request.medicationName(),
                request.dose(),
                MedicationRoute.valueOf(request.route()),
                request.givenAt(),
                request.lotNumber());
    }
}
