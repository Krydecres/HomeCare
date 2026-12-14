package vn.homecare.report.service.impl;

import jakarta.persistence.criteria.Predicate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.event.EventEnvelope;
import vn.homecare.report.dto.request.AuditLogSearchRequest;
import vn.homecare.report.dto.response.AuditLogResponse;
import vn.homecare.report.entity.AuditLog;
import vn.homecare.report.mapper.AuditLogMapper;
import vn.homecare.report.repository.AuditLogRepository;
import vn.homecare.report.service.AuditLogService;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    static final String CSV_HEADER =
            "occurred_at;actor;actor_role;action;resource_type;resource_id;reason;producer;correlation_id";
    private static final DateTimeFormatter LOCAL_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final AuditLogRepository repository;
    private final AuditLogMapper mapper;
    private final AuditEventRecorder auditEventRecorder;
    private final int exportMaxRows;

    public AuditLogServiceImpl(
            AuditLogRepository repository,
            AuditLogMapper mapper,
            AuditEventRecorder auditEventRecorder,
            @Value("${homecare.report.export-max-rows:10000}") int exportMaxRows) {
        this.repository = repository;
        this.mapper = mapper;
        this.auditEventRecorder = auditEventRecorder;
        this.exportMaxRows = exportMaxRows;
    }

    @Override
    @Transactional
    public void record(EventEnvelope<JsonNode> event) {
        if (repository.existsByEventId(event.eventId())) {
            return;
        }
        JsonNode p = event.payload();
        List<String> roles = p.has("actorRoles")
                ? StreamSupport.stream(p.get("actorRoles").spliterator(), false)
                        .map(JsonNode::asString)
                        .toList()
                : List.of();
        String roleText = String.join(",", roles);
        AuditLog log = AuditLog.of(
                        event.eventId(),
                        event.occurredAt(),
                        truncate(text(p, "actorId", "system"), 64),
                        roleText.isEmpty() ? null : truncate(roleText, 120),
                        truncate(event.producer() == null ? "unknown" : event.producer(), 40))
                .on(
                        truncate(text(p, "action", "UNKNOWN"), 60),
                        truncate(text(p, "resourceType", "Unknown"), 40),
                        uuid(p, "resourceId"))
                .context(text(p, "ipHash", null), event.correlationId(), text(p, "reason", null));
        repository.save(log);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(AuditLogSearchRequest request) {
        PageRequest page = PageRequest.of(
                request.pageOrDefault(), request.sizeOrDefault(), Sort.by(Sort.Direction.DESC, "occurredAt"));
        return repository.findAll(filter(request), page).map(mapper::toResponse);
    }

    @Override
    @Transactional
    public String exportCsv(AuditLogSearchRequest request) {
        List<AuditLog> rows = repository
                .findAll(filter(request), PageRequest.of(0, exportMaxRows, Sort.by(Sort.Direction.DESC, "occurredAt")))
                .getContent();
        StringBuilder csv = new StringBuilder("﻿").append(CSV_HEADER).append('\n');
        for (AuditLog log : rows) {
            csv.append(String.join(
                            ";",
                            LOCAL_TIME.format(log.getOccurredAt()),
                            csvCell(log.getActorRef()),
                            csvCell(log.getActorRole()),
                            csvCell(log.getAction()),
                            csvCell(log.getResourceType()),
                            csvCell(
                                    log.getResourceId() == null
                                            ? null
                                            : log.getResourceId().toString()),
                            csvCell(log.getReason()),
                            csvCell(log.getProducer()),
                            csvCell(log.getCorrelationId())))
                    .append('\n');
        }
        // Exporting the audit log is itself an audited action (US-13-004).
        auditEventRecorder.record("AUDIT_LOG_EXPORTED", "AuditLog", UUID.randomUUID(), "rows=" + rows.size());
        return csv.toString();
    }

    static Specification<AuditLog> filter(AuditLogSearchRequest r) {
        return (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (r.actorAccountId() != null) {
                where.add(cb.equal(root.get("actorAccountId"), r.actorAccountId()));
            }
            if (r.action() != null) {
                where.add(cb.equal(root.get("action"), r.action()));
            }
            if (r.resourceType() != null) {
                where.add(cb.equal(root.get("resourceType"), r.resourceType()));
            }
            if (r.resourceId() != null) {
                where.add(cb.equal(root.get("resourceId"), r.resourceId()));
            }
            if (r.from() != null) {
                where.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), r.from()));
            }
            if (r.to() != null) {
                where.add(cb.lessThan(root.get("occurredAt"), r.to()));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }

    /** CSV cell for Excel (vi-VN uses ';'): quoted when needed, formula prefixes neutralised (CSV injection). */
    static String csvCell(String value) {
        if (value == null) {
            return "";
        }
        String v = value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        if (v.contains(";") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }

    private static String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? fallback : value.asString();
    }

    private static UUID uuid(JsonNode node, String field) {
        String value = text(node, field, null);
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
