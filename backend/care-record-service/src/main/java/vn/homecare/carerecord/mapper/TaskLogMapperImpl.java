package vn.homecare.carerecord.mapper;

import org.springframework.stereotype.Component;
import vn.homecare.carerecord.dto.request.UpdateTaskLogRequest;
import vn.homecare.carerecord.dto.response.TaskLogResponse;
import vn.homecare.carerecord.entity.TaskLog;

/** Manual mapper for TaskLog. */
@Component
public class TaskLogMapperImpl implements TaskLogMapper {

    @Override
    public TaskLogResponse toResponse(TaskLog entity) {
        return new TaskLogResponse(
                entity.getId(),
                entity.getVisit().getId(),
                entity.getCareTaskId(),
                entity.getResult(),
                entity.getDoneAt(),
                entity.getReason(),
                entity.getNoteEnc());
    }

    @Override
    public void updateFromRequest(UpdateTaskLogRequest request, TaskLog entity) {
        entity.setResult(request.result());
        entity.setDoneAt(request.doneAt() != null ? request.doneAt() : entity.getDoneAt());
        entity.setReason(request.reason());
        entity.setNoteEnc(request.note());
    }
}
