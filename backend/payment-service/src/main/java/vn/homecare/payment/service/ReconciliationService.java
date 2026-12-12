package vn.homecare.payment.service;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.payment.dto.request.ReconciliationExceptionSearchRequest;
import vn.homecare.payment.dto.request.ResolveExceptionRequest;
import vn.homecare.payment.dto.request.RunReconciliationRequest;
import vn.homecare.payment.dto.response.ReconciliationExceptionResponse;
import vn.homecare.payment.dto.response.ReconciliationRunResponse;

/** Daily gateway reconciliation and accountant discrepancy resolution (US-10-008, API-SV11-018..020). */
public interface ReconciliationService {

    ReconciliationRunResponse runReconciliation(Jwt jwt, RunReconciliationRequest request);

    Page<ReconciliationExceptionResponse> searchExceptions(ReconciliationExceptionSearchRequest request);

    ReconciliationExceptionResponse resolveException(Jwt jwt, UUID exceptionId, ResolveExceptionRequest request);
}
