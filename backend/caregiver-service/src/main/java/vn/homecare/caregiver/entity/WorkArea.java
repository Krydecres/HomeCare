package vn.homecare.caregiver.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "work_areas")
@Getter
@Setter
public class WorkArea extends CaregiverBaseEntity {
    @Column(name = "caregiver_id", nullable = false, unique = true)
    private UUID caregiverId;

    @Column(name = "latitude", nullable = false)
    private double latitude;

    @Column(name = "longitude", nullable = false)
    private double longitude;

    @Column(name = "max_radius_km", nullable = false)
    private int maxRadiusKm = 10;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "service_ids", nullable = false, columnDefinition = "uuid[]")
    private UUID[] serviceIds = new UUID[0];
}
