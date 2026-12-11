package vn.homecare.booking.mapper;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.booking.dto.response.BookingResponse;
import vn.homecare.booking.dto.response.BookingTimelineItemResponse;
import vn.homecare.booking.dto.response.InternalBookingResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.BookingStatusHistory;

@Mapper
public interface BookingMapper {

    @Mapping(target = "bookingType", expression = "java(booking.getBookingType().name())")
    @Mapping(target = "status", expression = "java(booking.getStatus().name())")
    @Mapping(target = "channel", expression = "java(booking.getChannel().name())")
    @Mapping(target = "shifts", source = "shifts")
    BookingResponse toResponse(Booking booking, List<ShiftSummaryResponse> shifts);

    @Mapping(target = "bookingType", expression = "java(booking.getBookingType().name())")
    @Mapping(target = "status", expression = "java(booking.getStatus().name())")
    @Mapping(target = "shifts", source = "shifts")
    InternalBookingResponse toInternal(Booking booking, List<ShiftSummaryResponse> shifts);

    @Mapping(target = "occurredAt", source = "createdAt")
    BookingTimelineItemResponse toTimelineItem(BookingStatusHistory history);
}
