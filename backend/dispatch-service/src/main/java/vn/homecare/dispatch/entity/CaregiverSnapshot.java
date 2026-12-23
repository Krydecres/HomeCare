package vn.homecare.dispatch.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "caregiver_snapshots")
@Getter
@Setter
public class CaregiverSnapshot extends DispatchBaseEntity {
    @Column(name = "dispatch_request_id", nullable = false)
    private UUID dispatchRequestId;

    @Column(name = "caregiver_id", nullable = false)
    private UUID caregiverId;

    @Column(name = "caregiver_account_id")
    private UUID caregiverAccountId;

    @Column(name = "caregiver_type", nullable = false, length = 30)
    private String caregiverType;

    @Column(name = "level", nullable = false, length = 10)
    private String level;

    @Column(name = "partner_org_id")
    private UUID partnerOrgId;

    @Column(name = "latitude", nullable = false)
    private double latitude;

    @Column(name = "longitude", nullable = false)
    private double longitude;

    @Column(name = "radius_km", nullable = false)
    private int radiusKm;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "skills", nullable = false, columnDefinition = "text[]")
    private String[] skills = new String[0];

    @Column(name = "status", nullable = false, length = 24)
    private String status;

    @Column(name = "rating_avg", nullable = false)
    private double ratingAverage;

    @Column(name = "verified", nullable = false)
    private boolean verified;

    @Column(name = "license_valid", nullable = false)
    private boolean licenseValid;

    @Column(name = "probation", nullable = false)
    private boolean probation;
}
