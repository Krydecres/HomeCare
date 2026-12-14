package vn.homecare.booking.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.request.UploadPrescriptionRequest;
import vn.homecare.booking.dto.response.PrescriptionResponse;

/** Attaches and retrieves encrypted medical orders/prescriptions for medical bookings (US-05-015, API-SV08-008). */
public interface PrescriptionService {

    PrescriptionResponse uploadPrescription(Jwt jwt, UUID bookingId, UploadPrescriptionRequest request);

    List<PrescriptionResponse> listPrescriptions(Jwt jwt, UUID bookingId);
}
