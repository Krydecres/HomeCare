package vn.homecare.carerecord.mapper;

import org.springframework.stereotype.Component;
import vn.homecare.carerecord.dto.request.CreateCareNoteRequest;
import vn.homecare.carerecord.dto.response.CareNoteResponse;
import vn.homecare.carerecord.entity.CareNote;

/** Manual mapper for CareNote. */
@Component
public class CareNoteMapperImpl implements CareNoteMapper {

    @Override
    public CareNoteResponse toResponse(CareNote entity) {
        return new CareNoteResponse(
                entity.getId(),
                entity.getVisit().getId(),
                entity.getContentEnc(),
                entity.isHandover(),
                entity.getCreatedAt());
    }

    @Override
    public CareNote toEntity(CreateCareNoteRequest request) {
        return new CareNote(null, null, request.content(), request.isHandover());
    }
}
