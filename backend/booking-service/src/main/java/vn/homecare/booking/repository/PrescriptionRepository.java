package vn.homecare.booking.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.booking.entity.Prescription;

public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {

    List<Prescription> findByBookingIdOrderByCreatedAtDesc(UUID bookingId);
}
