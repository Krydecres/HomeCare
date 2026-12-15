package vn.homecare.review.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.review.entity.ReputationScore;

public interface ReputationScoreRepository extends JpaRepository<ReputationScore, UUID> {}
