package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Service area (province + ward 2-level hierarchy) and suspension state (DD-0071, US-04-004, US-13-008). */
@Entity
@Table(name = "service_areas")
@Getter
@Setter
@NoArgsConstructor
public class ServiceArea extends CatalogBaseEntity {

    @Column(name = "ward_code", length = 10, nullable = false, unique = true)
    private String wardCode;

    @Column(name = "province_code", length = 10, nullable = false)
    private String provinceCode;

    @Column(name = "province_name", length = 100, nullable = false)
    private String provinceName;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private AreaStatus status = AreaStatus.COMING_SOON;

    @Column(name = "center_lat")
    private Double centerLat;

    @Column(name = "center_lng")
    private Double centerLng;

    @Column(name = "radius_meters", nullable = false)
    private int radiusMeters = 5000;

    @Column(name = "boundary_geojson")
    private String boundaryGeojson;

    @Column(name = "suspension_reason")
    private String suspensionReason;

    @Column(name = "suspended_until")
    private Instant suspendedUntil;

    @Column(name = "emergency_suspension", nullable = false)
    private boolean emergencySuspension;
}
