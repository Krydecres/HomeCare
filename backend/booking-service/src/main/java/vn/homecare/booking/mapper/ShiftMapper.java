package vn.homecare.booking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.booking.dto.response.InternalShiftResponse;
import vn.homecare.booking.dto.response.ShiftDetailResponse;
import vn.homecare.booking.dto.response.ShiftResponse;
import vn.homecare.booking.dto.response.ShiftSummaryResponse;
import vn.homecare.booking.entity.Booking;
import vn.homecare.booking.entity.Shift;

@Mapper
public interface ShiftMapper {

    @Mapping(target = "id", source = "shift.id")
    @Mapping(target = "bookingId", source = "shift.bookingId")
    @Mapping(target = "shiftCode", source = "shift.shiftCode")
    @Mapping(target = "careRecipientId", source = "booking.careRecipientId")
    @Mapping(target = "careServiceId", source = "booking.careServiceId")
    @Mapping(target = "startAt", source = "shift.startAt")
    @Mapping(target = "endAt", source = "shift.endAt")
    @Mapping(target = "status", expression = "java(shift.getStatus().name())")
    @Mapping(target = "caregiverId", source = "shift.caregiverId")
    @Mapping(target = "backupCaregiverId", source = "shift.backupCaregiverId")
    @Mapping(target = "priceVnd", source = "shift.priceVnd")
    @Mapping(target = "wardCode", source = "booking.wardCode")
    @Mapping(target = "holdExpiresAt", source = "shift.holdExpiresAt")
    ShiftSummaryResponse toSummary(Shift shift, Booking booking);

    @Mapping(target = "id", source = "shift.id")
    @Mapping(target = "bookingId", source = "shift.bookingId")
    @Mapping(target = "bookingCode", source = "booking.bookingCode")
    @Mapping(target = "shiftCode", source = "shift.shiftCode")
    @Mapping(target = "customerId", source = "booking.customerId")
    @Mapping(target = "careRecipientId", source = "booking.careRecipientId")
    @Mapping(target = "careServiceId", source = "booking.careServiceId")
    @Mapping(target = "startAt", source = "shift.startAt")
    @Mapping(target = "endAt", source = "shift.endAt")
    @Mapping(target = "status", expression = "java(shift.getStatus().name())")
    @Mapping(target = "caregiverId", source = "shift.caregiverId")
    @Mapping(target = "backupCaregiverId", source = "shift.backupCaregiverId")
    @Mapping(target = "priceVnd", source = "shift.priceVnd")
    @Mapping(target = "extendedMinutes", source = "shift.extendedMinutes")
    @Mapping(target = "rescheduleCount", source = "shift.rescheduleCount")
    @Mapping(target = "wardCode", source = "booking.wardCode")
    @Mapping(target = "locationSnapshot", source = "visibleLocation")
    @Mapping(target = "notes", source = "visibleNotes")
    @Mapping(target = "holdExpiresAt", source = "shift.holdExpiresAt")
    @Mapping(target = "createdAt", source = "shift.createdAt")
    ShiftDetailResponse toDetail(Shift shift, Booking booking, String visibleLocation, String visibleNotes);

    @Mapping(target = "id", source = "shift.id")
    @Mapping(target = "bookingId", source = "shift.bookingId")
    @Mapping(target = "bookingCode", source = "booking.bookingCode")
    @Mapping(target = "shiftCode", source = "shift.shiftCode")
    @Mapping(target = "customerId", source = "booking.customerId")
    @Mapping(target = "careRecipientId", source = "booking.careRecipientId")
    @Mapping(target = "careServiceId", source = "booking.careServiceId")
    @Mapping(target = "startAt", source = "shift.startAt")
    @Mapping(target = "endAt", source = "shift.endAt")
    @Mapping(target = "status", expression = "java(shift.getStatus().name())")
    @Mapping(target = "caregiverId", source = "shift.caregiverId")
    @Mapping(target = "caregiverAccountId", expression = "java(shift.effectiveCaregiverAccountId())")
    @Mapping(target = "backupCaregiverId", source = "shift.backupCaregiverId")
    @Mapping(target = "backupCaregiverAccountId", source = "shift.backupCaregiverAccountId")
    @Mapping(target = "priceVnd", source = "shift.priceVnd")
    @Mapping(target = "incentiveVnd", source = "shift.incentiveVnd")
    @Mapping(target = "policyVersion", source = "booking.policyVersion")
    @Mapping(target = "wardCode", source = "booking.wardCode")
    @Mapping(target = "locationSnapshot", source = "booking.locationSnapshot")
    InternalShiftResponse toInternal(Shift shift, Booking booking);

    @Mapping(target = "status", expression = "java(shift.getStatus().name())")
    ShiftResponse toShiftResponse(Shift shift);
}
