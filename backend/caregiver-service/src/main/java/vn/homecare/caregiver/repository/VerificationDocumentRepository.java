package vn.homecare.caregiver.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.homecare.caregiver.entity.DocumentStatus;
import vn.homecare.caregiver.entity.DocumentType;
import vn.homecare.caregiver.entity.VerificationDocument;

public interface VerificationDocumentRepository extends JpaRepository<VerificationDocument, UUID> {
    List<VerificationDocument> findByCaregiverId(UUID caregiverId);

    List<VerificationDocument> findByCaregiverIdAndDocumentType(UUID caregiverId, DocumentType documentType);

    boolean existsByCaregiverIdAndDocumentTypeAndStatus(
            UUID caregiverId, DocumentType documentType, DocumentStatus status);

    List<VerificationDocument> findByStatusAndExpiresAtLessThanEqualAndExpiresAtGreaterThanEqual(
            DocumentStatus status, LocalDate upperBound, LocalDate lowerBound);

    List<VerificationDocument> findByStatusAndExpiresAtBefore(DocumentStatus status, LocalDate date);

    List<VerificationDocument> findByDocumentTypeInAndStatusAndReviewedAtBefore(
            List<DocumentType> documentTypes, DocumentStatus status, java.time.Instant reviewedBefore);
}
