package vn.homecare.carerecord.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import vn.homecare.carerecord.dto.request.UpdateTaskLogRequest;
import vn.homecare.carerecord.dto.response.TaskLogResponse;
import vn.homecare.carerecord.entity.TaskLog;

/** MapStruct mapper for TaskLog. */
@Mapper(componentModel = "spring")
public interface TaskLogMapper {

    TaskLogMapper INSTANCE = Mappers.getMapper(TaskLogMapper.class);

    TaskLogResponse toResponse(TaskLog entity);

    void updateFromRequest(UpdateTaskLogRequest request, @org.mapstruct.MappingTarget TaskLog entity);
}
