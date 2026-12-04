package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Hospital directory for inpatient companion care (DD-0072, US-04-008, US-02-012). */
@Entity
@Table(name = "hospitals")
@Getter
@Setter
@NoArgsConstructor
public class Hospital extends CatalogBaseEntity {

    @Column(name = "code", length = 30, nullable = false, unique = true)
    private String code;

    @Column(name = "name", length = 150, nullable = false)
    private String name;

    @Column(name = "ward_code", length = 10, nullable = false)
    private String wardCode;

    @Column(name = "address", length = 255, nullable = false)
    private String address;

    @Column(name = "latitude", nullable = false)
    private double latitude;

    @Column(name = "longitude", nullable = false)
    private double longitude;

    @Column(name = "geofence_radius_m", nullable = false)
    private int geofenceRadiusMeters = 250;

    @Column(name = "geofence_geojson")
    private String geofenceGeojson;

    @Column(name = "visiting_hours", length = 100)
    private String visitingHours;

    @Column(name = "notes")
    private String notes;

    @Column(name = "visible", nullable = false)
    private boolean visible = true;
}
