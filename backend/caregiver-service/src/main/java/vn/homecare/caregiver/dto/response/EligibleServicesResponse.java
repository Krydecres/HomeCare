package vn.homecare.caregiver.dto.response;

import java.util.List;
import java.util.UUID;

public record EligibleServicesResponse(List<UUID> serviceIds) {}
