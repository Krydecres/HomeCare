package vn.homecare.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Request a detailed 15-minute price quote before booking (API-SV08-001, US-05-002, US-05-003, US-05-004). */
public record CreateQuoteRequest(
        @NotNull UUID careRecipientId,
        @NotNull UUID careServiceId,

        @NotBlank @Pattern(regexp = "ONE_TIME|RECURRING|LONG_TERM|URGENT|HOSPITAL_SITTING")
        String bookingType,

        @NotNull Instant startAt,
        @NotNull Instant endAt,
        @Pattern(regexp = "HOUR|SHIFT_12H|SHIFT_24H|DAY") String priceUnit,
        @Size(max = 5) String caregiverLevel,
        @Size(max = 30) String promotionCode,
        UUID selectedCaregiverId,
        List<String> recurrenceDays,
        LocalDate untilDate,
        Boolean nightRestAvailable) {

    public CreateQuoteRequest(
            UUID careRecipientId,
            UUID careServiceId,
            String bookingType,
            Instant startAt,
            Instant endAt,
            String priceUnit,
            String caregiverLevel,
            String promotionCode,
            UUID selectedCaregiverId) {
        this(
                careRecipientId,
                careServiceId,
                bookingType,
                startAt,
                endAt,
                priceUnit,
                caregiverLevel,
                promotionCode,
                selectedCaregiverId,
                null,
                null,
                false);
    }

    public String priceUnitOrDefault() {
        return priceUnit == null || priceUnit.isBlank() ? "HOUR" : priceUnit;
    }

    public boolean isNightRestAvailable() {
        return Boolean.TRUE.equals(nightRestAvailable);
    }
}
