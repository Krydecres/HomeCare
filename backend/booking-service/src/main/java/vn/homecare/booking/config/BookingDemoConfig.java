package vn.homecare.booking.config;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.support.TransactionTemplate;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingChannel;
import vn.homecare.booking.entity.BookingStatus;
import vn.homecare.booking.entity.BookingType;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;
import vn.homecare.booking.repository.BookingRepository;
import vn.homecare.booking.repository.ShiftRepository;

/**
 * Idempotent demo data seeder covering all 7 booking statuses across elderly home care, medical wound care, and
 * hospital sitting in Quy Nhon Nam / Gia Lai (US-15-009, profile {@code demo} only; fake data, no real PII).
 */
@Configuration
@Profile("demo")
public class BookingDemoConfig {

    public static final UUID DEMO_CUSTOMER_ID = UUID.fromString("11110000-0000-7000-8000-000000000001");
    public static final UUID DEMO_RECIPIENT_ELDERLY = UUID.fromString("22220000-0000-7000-8000-000000000001");
    public static final UUID DEMO_RECIPIENT_HOSPITAL = UUID.fromString("22220000-0000-7000-8000-000000000002");
    public static final UUID DEMO_RECIPIENT_MOTHER_BABY = UUID.fromString("22220000-0000-7000-8000-000000000003");
    public static final UUID DEMO_SERVICE_CARE = UUID.fromString("33330000-0000-7000-8000-000000000001");
    public static final UUID DEMO_SERVICE_MEDICAL = UUID.fromString("33330000-0000-7000-8000-000000000002");
    public static final UUID DEMO_SERVICE_HOSPITAL = UUID.fromString("33330000-0000-7000-8000-000000000003");
    public static final UUID DEMO_CAREGIVER_L3 = UUID.fromString("44440000-0000-7000-8000-000000000001");
    public static final UUID DEMO_CAREGIVER_L2 = UUID.fromString("44440000-0000-7000-8000-000000000002");
    public static final UUID DEMO_CONFIRMED_BOOKING_ID = UUID.fromString("66660000-0000-7000-8000-000000000003");
    public static final UUID DEMO_CONFIRMED_SHIFT_ID = UUID.fromString("77770000-0000-7000-8000-000000000003");

    private record DemoCase(
            UUID bookingId,
            String bookingCode,
            UUID shiftId,
            String shiftCode,
            UUID recipientId,
            UUID serviceId,
            BookingType type,
            BookingStatus status,
            ShiftStatus shiftStatus,
            UUID caregiverId,
            String location,
            long amountVnd,
            long offsetHours) {}

    @Bean
    ApplicationRunner seedBookingDemoData(
            BookingRepository bookingRepository, ShiftRepository shiftRepository, TransactionTemplate txTemplate) {
        return args -> txTemplate.executeWithoutResult(status -> {
            Instant base = Instant.now().truncatedTo(ChronoUnit.HOURS);
            List<DemoCase> cases = List.of(
                    new DemoCase(
                            UUID.fromString("66660000-0000-7000-8000-000000000001"),
                            "BK-DEMO01",
                            UUID.fromString("77770000-0000-7000-8000-000000000001"),
                            "SH-DEMO01",
                            DEMO_RECIPIENT_ELDERLY,
                            DEMO_SERVICE_CARE,
                            BookingType.ONE_TIME,
                            BookingStatus.PENDING_PAYMENT,
                            ShiftStatus.SCHEDULED,
                            null,
                            "Số 12 Nguyễn Tất Thành (mẫu), Phường Quy Nhơn Nam, Gia Lai",
                            490_000L,
                            24),
                    new DemoCase(
                            UUID.fromString("66660000-0000-7000-8000-000000000002"),
                            "BK-DEMO02",
                            UUID.fromString("77770000-0000-7000-8000-000000000002"),
                            "SH-DEMO02",
                            DEMO_RECIPIENT_MOTHER_BABY,
                            DEMO_SERVICE_MEDICAL,
                            BookingType.URGENT,
                            BookingStatus.SEARCHING,
                            ShiftStatus.SCHEDULED,
                            null,
                            "Số 45 An Dương Vương (mẫu), Phường Quy Nhơn Nam, Gia Lai",
                            730_000L,
                            2),
                    new DemoCase(
                            DEMO_CONFIRMED_BOOKING_ID,
                            "BK-DEMO03",
                            DEMO_CONFIRMED_SHIFT_ID,
                            "SH-DEMO03",
                            DEMO_RECIPIENT_HOSPITAL,
                            DEMO_SERVICE_HOSPITAL,
                            BookingType.HOSPITAL_SITTING,
                            BookingStatus.CONFIRMED,
                            ShiftStatus.ASSIGNED,
                            DEMO_CAREGIVER_L3,
                            "BV Đa khoa Tỉnh Bình Định (cơ sở mẫu 1), Quy Nhơn",
                            810_000L,
                            48),
                    new DemoCase(
                            UUID.fromString("66660000-0000-7000-8000-000000000004"),
                            "BK-DEMO04",
                            UUID.fromString("77770000-0000-7000-8000-000000000004"),
                            "SH-DEMO04",
                            DEMO_RECIPIENT_ELDERLY,
                            DEMO_SERVICE_CARE,
                            BookingType.RECURRING,
                            BookingStatus.IN_PROGRESS,
                            ShiftStatus.CHECKED_IN,
                            DEMO_CAREGIVER_L2,
                            "BV Đa khoa Tỉnh Gia Lai (cơ sở mẫu 2)",
                            490_000L,
                            -1),
                    new DemoCase(
                            UUID.fromString("66660000-0000-7000-8000-000000000005"),
                            "BK-DEMO05",
                            UUID.fromString("77770000-0000-7000-8000-000000000005"),
                            "SH-DEMO05",
                            DEMO_RECIPIENT_ELDERLY,
                            DEMO_SERVICE_CARE,
                            BookingType.ONE_TIME,
                            BookingStatus.COMPLETED,
                            ShiftStatus.COMPLETED,
                            DEMO_CAREGIVER_L3,
                            "Số 88 Tây Sơn (mẫu), Phường Quy Nhơn Nam, Gia Lai",
                            490_000L,
                            -48),
                    new DemoCase(
                            UUID.fromString("66660000-0000-7000-8000-000000000006"),
                            "BK-DEMO06",
                            UUID.fromString("77770000-0000-7000-8000-000000000006"),
                            "SH-DEMO06",
                            DEMO_RECIPIENT_HOSPITAL,
                            DEMO_SERVICE_HOSPITAL,
                            BookingType.HOSPITAL_SITTING,
                            BookingStatus.CANCELLED,
                            ShiftStatus.CANCELLED,
                            null,
                            "BV Đa khoa Tỉnh Bình Định (cơ sở mẫu 1), Quy Nhơn",
                            810_000L,
                            72),
                    new DemoCase(
                            UUID.fromString("66660000-0000-7000-8000-000000000007"),
                            "BK-DEMO07",
                            UUID.fromString("77770000-0000-7000-8000-000000000007"),
                            "SH-DEMO07",
                            DEMO_RECIPIENT_ELDERLY,
                            DEMO_SERVICE_MEDICAL,
                            BookingType.LONG_TERM,
                            BookingStatus.NO_MATCH,
                            ShiftStatus.CANCELLED,
                            null,
                            "Khu vực lân cận Gia Lai (mẫu)",
                            730_000L,
                            96));

            for (DemoCase c : cases) {
                if (bookingRepository.findById(c.bookingId()).isEmpty()) {
                    Booking booking = new Booking(
                            c.bookingId(),
                            c.bookingCode(),
                            DEMO_CUSTOMER_ID,
                            c.recipientId(),
                            c.serviceId(),
                            c.type(),
                            1,
                            null,
                            "[{\"code\":\"DEMO\",\"label\":\"Dữ liệu mẫu demo\",\"amountVnd\":" + c.amountVnd() + "}]",
                            c.amountVnd(),
                            null,
                            "21550",
                            c.location(),
                            "Đơn mẫu demo (dữ liệu giả định)",
                            BookingChannel.WEB,
                            c.caregiverId(),
                            c.serviceId().equals(DEMO_SERVICE_MEDICAL),
                            c.status() == BookingStatus.PENDING_PAYMENT ? base.plus(15, ChronoUnit.MINUTES) : null,
                            DEMO_CUSTOMER_ID);
                    booking.transitionTo(c.status(), DEMO_CUSTOMER_ID);
                    bookingRepository.save(booking);
                }
                if (shiftRepository.findById(c.shiftId()).isEmpty()) {
                    Instant start = base.plus(c.offsetHours(), ChronoUnit.HOURS);
                    Shift shift = new Shift(
                            c.shiftId(),
                            c.bookingId(),
                            c.shiftCode(),
                            start,
                            start.plus(4, ChronoUnit.HOURS),
                            c.amountVnd(),
                            null,
                            DEMO_CUSTOMER_ID);
                    if (c.caregiverId() != null) {
                        shift.assignCaregiver(c.caregiverId(), null, DEMO_CUSTOMER_ID);
                    }
                    shift.updateStatus(c.shiftStatus(), DEMO_CUSTOMER_ID);
                    shiftRepository.save(shift);
                }
            }
        });
    }
}
