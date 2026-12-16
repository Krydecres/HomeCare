package vn.homecare.caregiver.dto.response;

import java.util.List;
import java.util.UUID;

public record WorkAreaResponse(double latitude, double longitude, int radiusKm, List<UUID> serviceIds) {}
