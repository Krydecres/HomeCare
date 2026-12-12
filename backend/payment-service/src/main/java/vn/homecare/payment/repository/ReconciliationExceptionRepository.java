package vn.homecare.payment.repository;

import java.util.Collection;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.payment.entity.ExceptionStatus;
import vn.homecare.payment.entity.ReconciliationException;

public interface ReconciliationExceptionRepository extends JpaRepository<ReconciliationException, UUID> {

    @Query("""
            SELECT r FROM ReconciliationException r
            WHERE (:statusesEmpty = true OR r.status IN :statuses)
            """)
    Page<ReconciliationException> searchByStatus(
            @Param("statusesEmpty") boolean statusesEmpty,
            @Param("statuses") Collection<ExceptionStatus> statuses,
            Pageable pageable);

    long countByStatusIn(Collection<ExceptionStatus> statuses);
}
