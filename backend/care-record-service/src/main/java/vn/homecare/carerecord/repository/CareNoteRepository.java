package vn.homecare.carerecord.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.CareNote;

public interface CareNoteRepository extends JpaRepository<CareNote, UUID> {

    Optional<CareNote> findByVisitId(UUID visitId);
}
