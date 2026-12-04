package vn.homecare.catalog.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.List;

/** Replace/update price rows for one care service (API-SV07-005, US-04-003). */
public record UpdateServicePricesRequest(@NotEmpty @Valid List<ServicePriceItem> prices) {

    public record ServicePriceItem(
            @NotBlank @Pattern(regexp = "HOUR|SHIFT_12H|SHIFT_24H|DAY")
            String priceUnit,

            @NotBlank @Pattern(regexp = "C[1-5]") String caregiverLevel,
            String wardCode,
            @Min(1000) long priceVnd,
            @NotNull LocalDate effectiveFrom,
            LocalDate effectiveTo) {}
}
