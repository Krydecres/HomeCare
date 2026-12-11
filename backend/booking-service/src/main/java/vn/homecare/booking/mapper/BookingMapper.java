package vn.homecare.booking.mapper;

import java.time.LocalDate;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.BookingTimelineItemResponse;
import vn.homecare.booking.dto.response.InternalBookingResponse;
import vn.homecare.booking.dto.response.PrescriptionResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingStatusHistory;
import vn.homecare.booking.entity.Prescription;

@Mapper
public interface BookingMapper {

    @Mapping(target = "bookingType", expression = "java(booking.getBookingType().name())")
    @Mapping(target = "status", expression = "java(booking.getStatus().name())")
    @Mapping(target = "channel", expression = "java(booking.getChannel().name())")
    @Mapping(target = "shifts", source = "shifts")
    BookingResponse toResponse(
            Booking booking, List<ShiftSummaryResponse> shifts, String rrule, LocalDate untilDate, String safetyNotice);

    default BookingResponse toResponse(Booking booking, List<ShiftSummaryResponse> shifts) {
        return toResponse(booking, shifts, null, null, null);
    }

    @Mapping(target = "bookingType", expression = "java(booking.getBookingType().name())")
    @Mapping(target = "status", expression = "java(booking.getStatus().name())")
    @Mapping(target = "shifts", source = "shifts")
    InternalBookingResponse toInternal(Booking booking, List<ShiftSummaryResponse> shifts);

    @Mapping(target = "occurredAt", source = "createdAt")
    BookingTimelineItemResponse toTimelineItem(BookingStatusHistory history);

    PrescriptionResponse toPrescriptionResponse(Prescription prescription);
}
