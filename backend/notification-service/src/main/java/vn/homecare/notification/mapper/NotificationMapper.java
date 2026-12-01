package vn.homecare.notification.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.notification.dto.response.BroadcastResponse;
import vn.homecare.notification.dto.response.NotificationResponse;
import vn.homecare.notification.dto.response.NotificationTemplateResponse;
import vn.homecare.notification.entity.Broadcast;
import vn.homecare.notification.entity.Notification;
import vn.homecare.notification.entity.NotificationTemplate;

/** Entities → DTO of the notification center, templates and broadcasts (R-06, NM-0284). */
@Mapper(componentModel = "spring")
public interface NotificationMapper {

    @Mapping(target = "type", expression = "java(notification.getType().name())")
    @Mapping(target = "read", expression = "java(notification.getReadAt() != null)")
    NotificationResponse toResponse(Notification notification);

    @Mapping(target = "id", source = "template.id")
    @Mapping(target = "createdAt", source = "template.createdAt")
    @Mapping(target = "channel", expression = "java(template.getChannel().name())")
    NotificationTemplateResponse toTemplateResponse(
            NotificationTemplate template, String previewTitle, String previewBody);

    @Mapping(target = "status", expression = "java(broadcast.getStatus().name())")
    @Mapping(target = "previewOnly", constant = "false")
    BroadcastResponse toBroadcastResponse(Broadcast broadcast);
}
