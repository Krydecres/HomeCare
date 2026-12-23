package vn.homecare.caregiver.dto.request;

import java.util.List;
import java.util.UUID;

public record EligibleServicesRequest(List<UUID> serviceIds) {}
