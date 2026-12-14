package vn.homecare.payment.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.payment.entity.Penalty;

public interface PenaltyRepository extends JpaRepository<Penalty, UUID> {}
