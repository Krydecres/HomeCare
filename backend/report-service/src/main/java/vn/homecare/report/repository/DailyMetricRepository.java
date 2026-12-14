package vn.homecare.report.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.report.entity.DailyMetric;
import vn.homecare.report.entity.MetricCode;

/** Read model of the dashboard (DD-0139). Counters only grow through {@link #increment}, which is atomic. */
public interface DailyMetricRepository extends JpaRepository<DailyMetric, UUID> {

    @Modifying
    @Query(value = """
                    INSERT INTO {h-schema}daily_metrics AS t (id, metric_date, ward_code, care_service_id, metric_code, metric_value,
                                               created_at, updated_at, version)
                    VALUES (CAST(:id AS uuid), :metricDate, :wardCode, CAST(:careServiceId AS uuid), :metricCode, :delta, now(), now(), 0)
                    ON CONFLICT (metric_date, ward_code,
                                 (COALESCE(care_service_id, '00000000-0000-0000-0000-000000000000'::uuid)), metric_code)
                    DO UPDATE SET metric_value = t.metric_value + EXCLUDED.metric_value,
                                  updated_at = now(), version = t.version + 1
                    """, nativeQuery = true)
    void increment(
            @Param("id") UUID id,
            @Param("metricDate") LocalDate metricDate,
            @Param("wardCode") String wardCode,
            @Param("careServiceId") UUID careServiceId,
            @Param("metricCode") String metricCode,
            @Param("delta") BigDecimal delta);

    /** Rows: [MetricCode, BigDecimal total]. */
    @Query("""
            SELECT m.metricCode, SUM(m.metricValue) FROM DailyMetric m
            WHERE m.metricDate BETWEEN :from AND :to
              AND (:wardCode IS NULL OR m.wardCode = :wardCode)
              AND (:careServiceId IS NULL OR m.careServiceId = :careServiceId)
            GROUP BY m.metricCode
            """)
    List<Object[]> totals(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("wardCode") String wardCode,
            @Param("careServiceId") UUID careServiceId);

    /** Rows: [LocalDate, MetricCode, BigDecimal total], one per day and metric. */
    @Query("""
            SELECT m.metricDate, m.metricCode, SUM(m.metricValue) FROM DailyMetric m
            WHERE m.metricDate BETWEEN :from AND :to
              AND (:wardCode IS NULL OR m.wardCode = :wardCode)
              AND (:careServiceId IS NULL OR m.careServiceId = :careServiceId)
              AND m.metricCode IN :codes
            GROUP BY m.metricDate, m.metricCode
            ORDER BY m.metricDate
            """)
    List<Object[]> dailySeries(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("wardCode") String wardCode,
            @Param("careServiceId") UUID careServiceId,
            @Param("codes") List<MetricCode> codes);

    /** Rows: [String wardCode, MetricCode, BigDecimal total]. */
    @Query("""
            SELECT m.wardCode, m.metricCode, SUM(m.metricValue) FROM DailyMetric m
            WHERE m.metricDate BETWEEN :from AND :to
              AND (:careServiceId IS NULL OR m.careServiceId = :careServiceId)
              AND m.metricCode IN :codes
            GROUP BY m.wardCode, m.metricCode
            """)
    List<Object[]> byWard(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("careServiceId") UUID careServiceId,
            @Param("codes") List<MetricCode> codes);
}
