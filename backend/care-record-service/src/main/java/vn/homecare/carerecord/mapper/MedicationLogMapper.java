package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import vn.homecare.carerecord.dto.request.RecordMedicationRequest;
import vn.homecare.carerecord.dto.response.MedicationLogResponse;
import vn.homecare.carerecord.entity.MedicationLog;

/** MapStruct mapper for MedicationLog. */
@Mapper(componentModel = "spring")
public interface MedicationLogMapper {

    MedicationLogMapper INSTANCE = Mappers.getMapper(MedicationLogMapper.class);

    MedicationLogResponse toResponse(MedicationLog entity);

    MedicationLog toEntity(RecordMedicationRequest request);
}
