package vn.homecare.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Care service definition and mandatory competency requirements (DD-0067, US-04-001, US-04-002). */
@Entity
@Table(name = "care_services")
@Getter
@Setter
@NoArgsConstructor
public class CareService extends CatalogBaseEntity {

    @Column(name = "code", length = 30, nullable = false, unique = true)
    private String code;

    @Column(name = "name", length = 150, nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", length = 30, nullable = false)
    private ServiceCategory category;

    @Column(name = "requires_medical", nullable = false)
    private boolean requiresMedical;

    @Column(name = "staff_type", length = 20, nullable = false)
    private String staffType = "CARE_WORKER";

    @Column(name = "min_level", length = 5, nullable = false)
    private String minLevel = "C1";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "required_skills", columnDefinition = "jsonb", nullable = false)
    private List<String> requiredSkills = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "included_tasks", columnDefinition = "jsonb", nullable = false)
    private List<String> includedTasks = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "excluded_tasks", columnDefinition = "jsonb", nullable = false)
    private List<String> excludedTasks = new ArrayList<>();

    @Column(name = "supplies_prepared_by", length = 30, nullable = false)
    private String suppliesPreparedBy = "CUSTOMER";

    @Column(name = "min_duration_hours", nullable = false)
    private int minDurationHours = 4;

    @Column(name = "required_staff_count", nullable = false)
    private int requiredStaffCount = 1;

    @Column(name = "requires_prescription", nullable = false)
    private boolean requiresPrescription;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "allowed_ward_codes", columnDefinition = "jsonb", nullable = false)
    private List<String> allowedWardCodes = new ArrayList<>();

    @Column(name = "description")
    private String description;

    @Column(name = "visible", nullable = false)
    private boolean visible = true;
}
