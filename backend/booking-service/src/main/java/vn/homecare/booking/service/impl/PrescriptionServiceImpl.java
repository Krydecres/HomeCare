package vn.homecare.booking.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.booking.dto.request.UploadPrescriptionRequest;
import vn.homecare.booking.dto.response.PrescriptionResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.Prescription;
import vn.homecare.booking.mapper.BookingMapper;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.PrescriptionRepository;
import vn.homecare.booking.repository.ShiftRepository;
import vn.homecare.booking.security.BookingActor;
import vn.homecare.booking.service.PrescriptionService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;
import vn.homecare.common.outbox.UuidV7;

/**
 * Validates and persists encrypted medical orders / prescriptions (US-05-015, DD-0088, API-SV08-008).
 */
@Service
public class PrescriptionServiceImpl implements PrescriptionService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/jpg", "image/png", "application/pdf");
    private static final int MAX_PRESCRIPTION_AGE_DAYS = 30;

    private final BookingRepository bookingRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final ShiftRepository shiftRepository;
    private final BookingMapper bookingMapper;
    private final AuditEventRecorder audit;
    private final Clock clock;

    public PrescriptionServiceImpl(
            BookingRepository bookingRepository,
            PrescriptionRepository prescriptionRepository,
            ShiftRepository shiftRepository,
            BookingMapper bookingMapper,
            AuditEventRecorder audit,
            Clock clock) {
        this.bookingRepository = bookingRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.shiftRepository = shiftRepository;
        this.bookingMapper = bookingMapper;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PrescriptionResponse uploadPrescription(Jwt jwt, UUID bookingId, UploadPrescriptionRequest request) {
        Booking booking = findBooking(bookingId);
        UUID actorId = BookingActor.accountId(jwt);
        boolean isDispatcher = BookingActor.hasRole(jwt, "DISPATCHER") || BookingActor.hasRole(jwt, "ADMIN");
        if (!isDispatcher && !booking.getCustomerId().equals(actorId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền tải y lệnh cho đơn này.");
        }

        String normalizedType = request.contentType().trim().toLowerCase();
        if (!ALLOWED_CONTENT_TYPES.contains(normalizedType)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "FILE_TYPE_NOT_ALLOWED",
                    "Y lệnh chỉ chấp nhận định dạng JPG, PNG hoặc PDF.");
        }

        Instant now = Instant.now(clock);
        LocalDate today = now.atZone(VN_ZONE).toLocalDate();
        if (request.issuedDate().isAfter(today)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST, "INVALID_ISSUED_DATE", "Ngày kê y lệnh không được ở tương lai.");
        }
        if (request.issuedDate().isBefore(today.minusDays(MAX_PRESCRIPTION_AGE_DAYS))
                || request.validUntil().isBefore(today)) {
            throw new BusinessException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "PRESCRIPTION_EXPIRED",
                    "Y lệnh đã quá hạn hiệu lực (> 30 ngày hoặc hết ngày điều trị).");
        }

        Prescription saved = prescriptionRepository.save(new Prescription(
                UuidV7.next(now),
                bookingId,
                request.fileKey().trim(),
                normalizedType,
                request.issuedBy().trim(),
                request.facilityName() != null ? request.facilityName().trim() : null,
                request.issuedDate(),
                request.validUntil(),
                request.summary()));
        audit.record("PRESCRIPTION_UPLOADED", "Prescription", saved.getId(), null);
        return bookingMapper.toPrescriptionResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrescriptionResponse> listPrescriptions(Jwt jwt, UUID bookingId) {
        Booking booking = findBooking(bookingId);
        UUID actorId = BookingActor.accountId(jwt);
        boolean isDispatcher = BookingActor.hasRole(jwt, "DISPATCHER") || BookingActor.hasRole(jwt, "ADMIN");
        boolean isOwner = booking.getCustomerId().equals(actorId);
        boolean isAssignedCaregiver = BookingActor.hasRole(jwt, "CAREGIVER")
                && shiftRepository.findByBookingIdOrderByStartAtAsc(bookingId).stream()
                        .anyMatch(s -> actorId.equals(s.getCaregiverId()));
        if (!isDispatcher && !isOwner && !isAssignedCaregiver) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Bạn không có quyền xem y lệnh của đơn này.");
        }
        return prescriptionRepository.findByBookingIdOrderByCreatedAtDesc(bookingId).stream()
                .map(bookingMapper::toPrescriptionResponse)
                .toList();
    }

    private Booking findBooking(UUID bookingId) {
        return bookingRepository
                .findById(bookingId)
                .orElseThrow(
                        () -> new BusinessException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy đơn."));
    }
}
