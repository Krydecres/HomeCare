package vn.homecare.caregiver.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.caregiver.entity.WorkArea;

public interface WorkAreaRepository extends JpaRepository<WorkArea, UUID> {
    Optional<WorkArea> findByCaregiverId(UUID caregiverId);

    @Query(
            value = "SELECT c.id FROM caregiver.caregivers c JOIN caregiver.work_areas wa ON wa.caregiver_id = c.id "
                    + "JOIN caregiver.partner_organizations po ON po.id = c.partner_org_id "
                    + "WHERE c.status = 'ACTIVE' AND po.status = 'ACTIVE' "
                    + "AND extensions.ST_DWithin(wa.home_location, extensions.ST_SetSRID(extensions.ST_MakePoint(:longitude,:latitude),4326)::extensions.geography, "
                    + "LEAST(wa.max_radius_km,:radiusKm) * 1000) "
                    + "AND (:serviceId IS NULL OR :serviceId = ANY(wa.service_ids))",
            nativeQuery = true)
    List<UUID> findEligibleCaregiverIds(
            @Param("latitude") double latitude,
            @Param("longitude") double longitude,
            @Param("radiusKm") int radiusKm,
            @Param("serviceId") UUID serviceId);

    @Query(
            value =
                    "SELECT wa.caregiver_id FROM caregiver.work_areas wa "
                            + "WHERE extensions.ST_DWithin(wa.home_location, extensions.ST_SetSRID(extensions.ST_MakePoint(:longitude,:latitude),4326)::extensions.geography, 20000)",
            nativeQuery = true)
    List<UUID> findNearbyCaregiverIds(@Param("latitude") double latitude, @Param("longitude") double longitude);
}
