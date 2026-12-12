package vn.homecare.notification.mapper;

import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.notification.dto.response.MessageResponse;
import vn.homecare.notification.entity.Message;

/** Message → DTO (R-06). {@code attachmentUrl} is a short-lived presigned link computed by the service. */
@Mapper(componentModel = "spring")
public interface MessageMapper {

    @Mapping(target = "id", source = "message.id")
    @Mapping(target = "createdAt", source = "message.createdAt")
    @Mapping(target = "senderAccountId", source = "message.senderAccountId")
    @Mapping(target = "content", source = "message.content")
    @Mapping(target = "masked", source = "message.masked")
    MessageResponse toResponse(Message message, UUID shiftId, boolean mine, String attachmentUrl);
}
