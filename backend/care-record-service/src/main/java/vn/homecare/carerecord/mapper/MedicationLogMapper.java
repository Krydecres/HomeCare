package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.carerecord.dto.request.RecordMedicationRequest;
import vn.homecare.carerecord.dto.response.MedicationLogResponse;
import vn.homecare.carerecord.entity.MedicationLog;

@Mapper(componentModel = "spring")
public interface MedicationLogMapper {

    @Mapping(target = "visitId", source = "visit.id")
    MedicationLogResponse toResponse(MedicationLog entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "visit", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    MedicationLog toEntity(RecordMedicationRequest request);
}
