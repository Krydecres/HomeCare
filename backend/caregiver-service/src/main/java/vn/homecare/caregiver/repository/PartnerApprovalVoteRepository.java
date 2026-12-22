package vn.homecare.caregiver.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.PartnerApprovalVote;

public interface PartnerApprovalVoteRepository extends JpaRepository<PartnerApprovalVote, UUID> {
    boolean existsByTargetTypeAndTargetIdAndApproverId(String targetType, UUID targetId, UUID approverId);

    long countByTargetTypeAndTargetIdAndVote(String targetType, UUID targetId, String vote);
}
