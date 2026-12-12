package vn.homecare.report.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.report.dto.response.AuditLogResponse;
import vn.homecare.report.entity.AuditLog;

/** AuditLog → DTO (R-06). The IP hash itself never leaves the service. */
@Mapper(componentModel = "spring")
public interface AuditLogMapper {

    @Mapping(target = "ipRecorded", expression = "java(log.getIpHash() != null)")
    AuditLogResponse toResponse(AuditLog log);
}
