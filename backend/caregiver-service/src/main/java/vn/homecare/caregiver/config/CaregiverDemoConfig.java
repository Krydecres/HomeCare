package vn.homecare.caregiver.config;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import vn.homecare.common.security.EncryptedStringConverter;

/**
 * Idempotent demo seeder for verified partner hospitals and multi-level caregivers (C1, C2, C3, C4) aligned with
 * identity-service ({@code demo.caregiver}), catalog-service, booking-service, care-record-service, and payment-service
 * (US-15-009, profile {@code demo} only; fake data, no real PII).
 */
@Configuration
@Profile("demo")
public class CaregiverDemoConfig {

    public static final UUID DEMO_PARTNER_ORG_1_ID = UUID.fromString("0193f0a2-0000-7000-8000-00000000a001");
    public static final UUID DEMO_PARTNER_ORG_2_ID = UUID.fromString("0193f0a2-0000-7000-8000-00000000a002");
    public static final UUID DEMO_ADMIN_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000006");

    public static final UUID DEMO_CAREGIVER_C3_ID = UUID.fromString("44440000-0000-7000-8000-000000000001");
    public static final UUID DEMO_CAREGIVER_C3_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000004");
    public static final UUID DEMO_CAREGIVER_C2_ID = UUID.fromString("44440000-0000-7000-8000-000000000002");
    public static final UUID DEMO_CAREGIVER_C2_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000009");
    public static final UUID DEMO_CAREGIVER_C4_ID = UUID.fromString("44440000-0000-7000-8000-000000000003");
    public static final UUID DEMO_CAREGIVER_C4_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000010");
    public static final UUID DEMO_CAREGIVER_C1_ID = UUID.fromString("44440000-0000-7000-8000-000000000004");
    public static final UUID DEMO_CAREGIVER_C1_ACCOUNT_ID = UUID.fromString("11110000-0000-7000-8000-000000000011");

    private static final String SERVICE_IDS_ALL =
            "{01936000-0000-7000-8000-000000000101,01936000-0000-7000-8000-000000000102,"
                    + "01936000-0000-7000-8000-000000000103,01936000-0000-7000-8000-000000000104}";
    private static final String SERVICE_IDS_NON_MEDICAL =
            "{01936000-0000-7000-8000-000000000101,01936000-0000-7000-8000-000000000104}";

    private record DemoCaregiverSpec(
            UUID id,
            UUID accountId,
            String fullName,
            LocalDate dob,
            String gender,
            String caregiverType,
            String title,
            String level,
            double ratingAvg,
            int reviewCount,
            int completedShifts,
            int reputationScore,
            UUID partnerOrgId,
            boolean probation,
            String department,
            String position,
            String serviceIdsArrayLiteral,
            List<String> skills,
            boolean medicalLicense) {}

    @Bean
    ApplicationRunner seedCaregiverDemoData(
            JdbcTemplate jdbcTemplate,
            EncryptedStringConverter encryptedStringConverter,
            TransactionTemplate txTemplate) {
        return args -> txTemplate.executeWithoutResult(status -> {
            Timestamp now = Timestamp.from(Instant.parse("2026-12-23T00:00:00Z"));

            seedPartnerOrganization(
                    jdbcTemplate,
                    DEMO_PARTNER_ORG_1_ID,
                    "Bệnh viện Đa khoa Tỉnh Gia Lai – Cơ sở Quy Nhơn (Demo)",
                    "DEMO-TAX-BV01",
                    "GPHD-DEMO-001",
                    "106 Nguyễn Huệ, Phường Quy Nhơn Nam, Tỉnh Gia Lai",
                    13.7695,
                    109.2286,
                    UUID.fromString("0193f0a2-0000-7000-8000-00000000c001"),
                    500,
                    now);
            seedPartnerOrganization(
                    jdbcTemplate,
                    DEMO_PARTNER_ORG_2_ID,
                    "Bệnh viện Chỉnh hình & Phục hồi chức năng Quy Nhơn (Demo)",
                    "DEMO-TAX-BV02",
                    "GPHD-DEMO-002",
                    "02 Ngô Mây, Phường Quy Nhơn Nam, Tỉnh Gia Lai",
                    13.7586,
                    109.2189,
                    UUID.fromString("0193f0a2-0000-7000-8000-00000000c002"),
                    500,
                    now);

            List<DemoCaregiverSpec> specs = List.of(
                    new DemoCaregiverSpec(
                            DEMO_CAREGIVER_C3_ID,
                            DEMO_CAREGIVER_C3_ACCOUNT_ID,
                            "Phạm Thị Điều Dưỡng (Demo)",
                            LocalDate.of(1992, 5, 14),
                            "FEMALE",
                            "NURSE_MEDICAL",
                            "Điều dưỡng viên",
                            "C3",
                            4.90,
                            120,
                            135,
                            98,
                            DEMO_PARTNER_ORG_1_ID,
                            false,
                            "Khoa Nội tổng hợp",
                            "Điều dưỡng chính",
                            SERVICE_IDS_ALL,
                            List.of("BASIC_ADL", "VITAL_SIGNS", "HOSPITAL_COMPANION", "POST_OP_WOUND"),
                            true),
                    new DemoCaregiverSpec(
                            DEMO_CAREGIVER_C2_ID,
                            DEMO_CAREGIVER_C2_ACCOUNT_ID,
                            "Nguyễn Văn Chăm Sóc C2 (Demo)",
                            LocalDate.of(1995, 9, 22),
                            "MALE",
                            "CAREGIVER",
                            "Chăm sóc viên",
                            "C2",
                            4.70,
                            35,
                            42,
                            94,
                            DEMO_PARTNER_ORG_2_ID,
                            false,
                            "Khoa Phục hồi chức năng",
                            "Hộ lý chăm sóc",
                            SERVICE_IDS_NON_MEDICAL,
                            List.of("BASIC_ADL", "VITAL_SIGNS", "HOSPITAL_COMPANION"),
                            false),
                    new DemoCaregiverSpec(
                            DEMO_CAREGIVER_C4_ID,
                            DEMO_CAREGIVER_C4_ACCOUNT_ID,
                            "Trần Thị Chuyên Khoa C4 (Demo)",
                            LocalDate.of(1988, 3, 8),
                            "FEMALE",
                            "NURSE_MEDICAL",
                            "Điều dưỡng chuyên khoa Sản - Nhi",
                            "C4",
                            4.95,
                            210,
                            240,
                            99,
                            DEMO_PARTNER_ORG_1_ID,
                            false,
                            "Khoa Sản - Nhi",
                            "Điều dưỡng trưởng ca",
                            SERVICE_IDS_ALL,
                            List.of("BASIC_ADL", "VITAL_SIGNS", "POST_OP_WOUND", "NEWBORN_POSTPARTUM"),
                            true),
                    new DemoCaregiverSpec(
                            DEMO_CAREGIVER_C1_ID,
                            DEMO_CAREGIVER_C1_ACCOUNT_ID,
                            "Lê Văn Mới Xác Minh C1 (Demo)",
                            LocalDate.of(1999, 11, 3),
                            "MALE",
                            "CAREGIVER",
                            "Chăm sóc viên sinh hoạt",
                            "C1",
                            4.50,
                            4,
                            5,
                            90,
                            DEMO_PARTNER_ORG_2_ID,
                            true,
                            "Khoa Chăm sóc hỗ trợ",
                            "Chăm sóc viên tập sự",
                            SERVICE_IDS_NON_MEDICAL,
                            List.of("BASIC_ADL", "HOSPITAL_COMPANION"),
                            false));

            for (DemoCaregiverSpec spec : specs) {
                seedCaregiver(jdbcTemplate, encryptedStringConverter, spec, now);
            }
        });
    }

    private static void seedPartnerOrganization(
            JdbcTemplate jdbcTemplate,
            UUID partnerOrgId,
            String name,
            String taxCode,
            String licenseNumber,
            String address,
            double lat,
            double lng,
            UUID contractId,
            int hospitalShareBps,
            Timestamp now) {
        jdbcTemplate.update(
                """
                INSERT INTO caregiver.partner_organizations (
                    id, name, tax_code, license_number, license_expires_at, address, latitude, longitude,
                    status, contact_name, created_at, updated_at, version
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', 'Ban Quản Lý Đối Tác (Demo)', ?, ?, 0)
                ON CONFLICT (id) DO NOTHING
                """,
                partnerOrgId,
                name,
                taxCode,
                licenseNumber,
                Date.valueOf(LocalDate.of(2029, 12, 31)),
                address,
                lat,
                lng,
                now,
                now);

        jdbcTemplate.update(
                """
                INSERT INTO caregiver.partner_contracts (
                    id, partner_org_id, contract_version, hospital_share_bps, effective_from, effective_to,
                    created_at, updated_at, version
                ) VALUES (?, ?, 1, ?, ?, NULL, ?, ?, 0)
                ON CONFLICT (partner_org_id, contract_version) DO NOTHING
                """, contractId, partnerOrgId, hospitalShareBps, Date.valueOf(LocalDate.of(2026, 1, 1)), now, now);
    }

    private static void seedCaregiver(
            JdbcTemplate jdbcTemplate, EncryptedStringConverter converter, DemoCaregiverSpec spec, Timestamp now) {
        jdbcTemplate.update(
                """
                INSERT INTO caregiver.caregivers (
                    id, account_id, full_name, date_of_birth, gender, languages, caregiver_type, title,
                    status, level, rating_avg, review_count, completed_shift_count, confirmed_complaint_count,
                    reputation_score, partner_org_id, probation, created_at, updated_at, version
                ) VALUES (
                    ?, ?, ?, ?, ?, ARRAY['Tiếng Việt']::text[], ?, ?,
                    'ACTIVE', ?, ?, ?, ?, 0, ?, ?, ?, ?, ?, 0
                )
                ON CONFLICT (account_id) DO NOTHING
                """,
                spec.id(),
                spec.accountId(),
                spec.fullName(),
                Date.valueOf(spec.dob()),
                spec.gender(),
                spec.caregiverType(),
                spec.title(),
                spec.level(),
                spec.ratingAvg(),
                spec.reviewCount(),
                spec.completedShifts(),
                spec.reputationScore(),
                spec.partnerOrgId(),
                spec.probation(),
                now,
                now);

        UUID caregiverId = jdbcTemplate.queryForObject(
                "SELECT id FROM caregiver.caregivers WHERE account_id = ?", UUID.class, spec.accountId());

        jdbcTemplate.update(
                """
                INSERT INTO caregiver.staff_affiliations (
                    id, caregiver_id, partner_org_id, department, position, status, approved_by, approved_at,
                    assessment_note, created_at, updated_at, version
                ) VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, ?, 'Dữ liệu mẫu demo US-15-009', ?, ?, 0)
                ON CONFLICT DO NOTHING
                """,
                UUID.nameUUIDFromBytes(("demo-affiliation-" + spec.id()).getBytes()),
                caregiverId,
                spec.partnerOrgId(),
                spec.department(),
                spec.position(),
                DEMO_ADMIN_ACCOUNT_ID,
                now,
                now,
                now);

        jdbcTemplate.update(
                """
                INSERT INTO caregiver.verification_checks (
                    id, caregiver_id, check_type, result, score, checked_by, checked_at, note,
                    created_at, updated_at, version
                ) VALUES (?, ?, 'EKYC', 'MATCHED', 99.0, ?, ?, 'Demo eKYC verified', ?, ?, 0)
                ON CONFLICT (id) DO NOTHING
                """,
                UUID.nameUUIDFromBytes(("demo-ekyc-" + spec.id()).getBytes()),
                caregiverId,
                DEMO_ADMIN_ACCOUNT_ID,
                now,
                now,
                now);

        if (spec.medicalLicense()) {
            jdbcTemplate.update(
                    """
                    INSERT INTO caregiver.verification_documents (
                        id, caregiver_id, doc_type, file_key_enc, doc_number_enc, issued_at, expires_at,
                        status, reviewed_by, reviewed_at, created_at, updated_at, version
                    ) VALUES (?, ?, 'PRACTICE_LICENSE', ?, ?, ?, ?, 'VERIFIED', ?, ?, ?, ?, 0)
                    ON CONFLICT (id) DO NOTHING
                    """,
                    UUID.nameUUIDFromBytes(("demo-license-" + spec.id()).getBytes()),
                    caregiverId,
                    converter.convertToDatabaseColumn(
                            "demo/licenses/" + spec.level().toLowerCase() + ".pdf"),
                    converter.convertToDatabaseColumn("GPHN-DEMO-" + spec.level()),
                    Date.valueOf(LocalDate.of(2024, 1, 1)),
                    Date.valueOf(LocalDate.of(2029, 12, 31)),
                    DEMO_ADMIN_ACCOUNT_ID,
                    now,
                    now,
                    now);
        }

        for (String skill : spec.skills()) {
            jdbcTemplate.update(
                    """
                    INSERT INTO caregiver.caregiver_skills (id, caregiver_id, skill_code, source)
                    VALUES (?, ?, ?, 'VERIFIED')
                    ON CONFLICT (caregiver_id, skill_code) DO NOTHING
                    """,
                    UUID.nameUUIDFromBytes(("demo-skill-" + spec.id() + "-" + skill).getBytes()),
                    caregiverId,
                    skill);
        }

        jdbcTemplate.update(
                """
                INSERT INTO caregiver.work_areas (
                    id, caregiver_id, latitude, longitude, max_radius_km, service_ids,
                    created_at, updated_at, version
                ) VALUES (?, ?, 13.7580, 109.2190, 15, ?::uuid[], ?, ?, 0)
                ON CONFLICT (caregiver_id) DO NOTHING
                """,
                UUID.nameUUIDFromBytes(("demo-area-" + spec.id()).getBytes()),
                caregiverId,
                spec.serviceIdsArrayLiteral(),
                now,
                now);

        for (int day = 1; day <= 7; day++) {
            jdbcTemplate.update(
                    """
                    INSERT INTO caregiver.weekly_availabilities (
                        id, caregiver_id, day_of_week, start_time, end_time
                    ) VALUES (?, ?, ?, ?, ?)
                    ON CONFLICT (caregiver_id, day_of_week, start_time, end_time) DO NOTHING
                    """,
                    UUID.nameUUIDFromBytes(("demo-avail-" + spec.id() + "-" + day).getBytes()),
                    caregiverId,
                    day,
                    Time.valueOf(LocalTime.of(7, 0)),
                    Time.valueOf(LocalTime.of(21, 0)));
        }
    }
}
