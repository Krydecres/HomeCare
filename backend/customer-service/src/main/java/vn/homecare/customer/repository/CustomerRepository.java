package vn.homecare.customer.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.customer.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findByAccountIdAndDeletedAtIsNull(UUID accountId);

    Optional<Customer> findByAccountId(UUID accountId);
}
