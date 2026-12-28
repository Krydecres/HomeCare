package vn.homecare.dispatch.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BookingShiftView(UUID careRecipientId, long priceVnd, String wardCode) {}
