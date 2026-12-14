package vn.homecare.report.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;

/**
 * Daily counter per ward (and service) – read model of the admin dashboard (DD-0139, US-13-001). Rows are created and
 * incremented only by the atomic upsert in {@code DailyMetricRepository}.
 */
@Entity
@Table(name = "daily_metrics")
@Getter
public class DailyMetric extends BaseEntity {

    @Column(name = "metric_date", nullable = false)
    private LocalDate metricDate;

    @Column(name = "ward_code", nullable = false, length = 10)
    private String wardCode;

    @Column(name = "care_service_id")
    private UUID careServiceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "metric_code", nullable = false, length = 40)
    private MetricCode metricCode;

    @Column(name = "metric_value", nullable = false, precision = 16, scale = 2)
    private BigDecimal metricValue;

    protected DailyMetric() {}
}
