package vn.homecare.incident.dto.request;

/** API-SV14-003: Tìm kiếm sự cố. */
public record IncidentSearchRequest(
        String priority, String status, String incidentType, Integer page, Integer pageSize) {}
