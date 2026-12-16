package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import vn.homecare.carerecord.dto.request.UpdateTaskLogRequest;
import vn.homecare.carerecord.dto.response.TaskLogResponse;
import vn.homecare.carerecord.entity.TaskLog;

@Mapper(componentModel = "spring")
public interface TaskLogMapper {

    @Mapping(target = "visitId", source = "visit.id")
    TaskLogResponse toResponse(TaskLog entity);

    void updateFromRequest(UpdateTaskLogRequest request, @MappingTarget TaskLog entity);
}
