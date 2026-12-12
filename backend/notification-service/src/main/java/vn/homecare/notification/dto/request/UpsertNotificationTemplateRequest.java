package vn.homecare.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;
import vn.homecare.notification.entity.DeliveryChannel;

/**
 * API-SV12-008 (US-11-005): saving creates a new version. With {@code previewOnly=true} nothing is saved and the
 * response carries the text rendered with {@code sampleVariables} ("xem trước trước khi lưu").
 */
public record UpsertNotificationTemplateRequest(
        @NotNull DeliveryChannel channel,
        @NotBlank @Pattern(regexp = "[a-z]{2}") String language,
        @NotBlank @Size(max = 200) String titleTemplate,
        @NotBlank @Size(max = 4000) String bodyTemplate,
        Map<@Pattern(regexp = "[a-zA-Z]{1,30}") String, @Size(max = 200) String> sampleVariables,
        Boolean previewOnly) {}
