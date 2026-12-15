package vn.homecare.catalog.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.homecare.catalog.entity.PolicyStatus;
import vn.homecare.catalog.entity.PolicyVersion;

public interface PolicyVersionRepository extends JpaRepository<PolicyVersion, UUID> {
    Optional<PolicyVersion> findByPolicyVersion(int policyVersion);

    Optional<PolicyVersion> findFirstByStatusOrderByPolicyVersionDesc(PolicyStatus status);

    List<PolicyVersion> findAllByOrderByPolicyVersionDesc();

    @Query("select coalesce(max(p.policyVersion), 0) from PolicyVersion p")
    int findMaxPolicyVersion();
}
