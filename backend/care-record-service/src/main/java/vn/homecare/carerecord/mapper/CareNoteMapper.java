package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import vn.homecare.carerecord.dto.request.CreateCareNoteRequest;
import vn.homecare.carerecord.dto.response.CareNoteResponse;
import vn.homecare.carerecord.entity.CareNote;

/** MapStruct mapper for CareNote. */
@Mapper(componentModel = "spring")
public interface CareNoteMapper {

    CareNoteMapper INSTANCE = Mappers.getMapper(CareNoteMapper.class);

    CareNoteResponse toResponse(CareNote entity);

    CareNote toEntity(CreateCareNoteRequest request);
}
