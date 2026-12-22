package vn.homecare.carerecord.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.carerecord.entity.VisitPhoto;

public interface VisitPhotoRepository extends JpaRepository<VisitPhoto, UUID> {

    List<VisitPhoto> findByVisitId(UUID visitId);
}
