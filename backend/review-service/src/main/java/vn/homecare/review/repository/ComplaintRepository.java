package vn.homecare.review.repository;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.review.entity.Complaint;
import vn.homecare.review.entity.ComplaintCategory;
import vn.homecare.review.entity.ComplaintStatus;

public interface ComplaintRepository extends JpaRepository<Complaint, UUID> {
    Page<Complaint> findByComplainantAccountIdOrderByCreatedAtDesc(UUID complainantAccountId, Pageable pageable);

    Page<Complaint> findByTargetCaregiverIdOrderByCreatedAtDesc(UUID targetCaregiverId, Pageable pageable);

    Page<Complaint> findByStatusOrderByCreatedAtDesc(ComplaintStatus status, Pageable pageable);

    Page<Complaint> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByTargetCaregiverIdAndCategory(UUID targetCaregiverId, ComplaintCategory category);

    long countByTargetCaregiverIdAndStatus(UUID targetCaregiverId, ComplaintStatus status);
}
