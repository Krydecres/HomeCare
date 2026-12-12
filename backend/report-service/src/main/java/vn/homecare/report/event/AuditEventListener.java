package vn.homecare.report.event;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.common.event.EventSubscriptions;
import vn.homecare.common.event.IdempotentConsumer;
import vn.homecare.report.config.ReportMessagingConfig;
import vn.homecare.report.service.AuditLogService;

/** {@code audit.recorded} from every service → central audit log (US-13-004). Idempotent per eventId (R-09). */
@Component
public class AuditEventListener {

    private final AuditLogService auditLogService;
    private final IdempotentConsumer idempotentConsumer;
    private final JsonMapper jsonMapper;

    public AuditEventListener(
            AuditLogService auditLogService, IdempotentConsumer idempotentConsumer, JsonMapper jsonMapper) {
        this.auditLogService = auditLogService;
        this.idempotentConsumer = idempotentConsumer;
        this.jsonMapper = jsonMapper;
    }

    @RabbitListener(queues = ReportMessagingConfig.AUDIT_QUEUE)
    public void onAuditRecorded(Message message) {
        EventEnvelope<JsonNode> event = EventSubscriptions.read(jsonMapper, message);
        idempotentConsumer.runOnce(
                event.eventId(), ReportMessagingConfig.AUDIT_QUEUE, () -> auditLogService.record(event));
    }
}
