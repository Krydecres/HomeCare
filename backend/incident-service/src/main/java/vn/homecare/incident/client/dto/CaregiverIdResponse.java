package vn.homecare.incident.client.dto;

import java.util.UUID;

/** Phản hồi từ caregiver-service: tra cứu caregiverId từ accountId (API-SV06-040). */
public record CaregiverIdResponse(UUID caregiverId) {}
