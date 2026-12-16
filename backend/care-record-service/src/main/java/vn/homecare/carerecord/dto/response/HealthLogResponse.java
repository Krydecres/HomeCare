package vn.homecare.carerecord.dto.response;

import java.util.List;
import java.util.UUID;

/** API-SV10-015: Nhật ký sức khỏe. */
public record HealthLogResponse(
        UUID careRecipientId, List<VitalSignsResponse> vitalSigns, Integer page, Integer pageSize, Long total) {}
