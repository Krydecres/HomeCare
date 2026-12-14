package vn.homecare.booking.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.booking.entity.Quote;

public interface QuoteRepository extends JpaRepository<Quote, UUID> {}
