package vn.homecare.catalog.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;

/** Configure surcharge rules (API-SV07-006, US-04-003). */
public record UpdateSurchargesRequest(@NotEmpty @Valid List<SurchargeItem> surcharges) {

    public record SurchargeItem(
            @NotBlank @Pattern(regexp = "NIGHT|WEEKEND|HOLIDAY|URGENT|TWO_STAFF")
            String surchargeType,

            @Min(0) @Max(10000) int rateBps,
            @Min(0) long flatAmountVnd,
            Map<String, Object> rule,
            boolean active) {}
}
