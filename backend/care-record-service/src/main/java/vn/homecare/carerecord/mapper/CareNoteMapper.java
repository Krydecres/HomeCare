package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.carerecord.dto.request.CreateCareNoteRequest;
import vn.homecare.carerecord.dto.response.CareNoteResponse;
import vn.homecare.carerecord.entity.CareNote;

@Mapper(componentModel = "spring")
public interface CareNoteMapper {

    @Mapping(target = "visitId", source = "visit.id")
    CareNoteResponse toResponse(CareNote entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "visit", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    CareNote toEntity(CreateCareNoteRequest request);
}
