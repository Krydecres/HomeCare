package vn.homecare.carerecord.service;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.carerecord.dto.request.HealthLogRequest;
import vn.homecare.carerecord.dto.response.HealthLogResponse;
import vn.homecare.carerecord.dto.response.LiveVisitResponse;

/** Nhật ký sức khỏe + theo dõi trực tiếp (API-SV10-014, API-SV10-015). */
public interface HealthLogService {

    LiveVisitResponse getLiveVisit(Jwt jwt, UUID shiftId);

    HealthLogResponse getHealthLog(Jwt jwt, HealthLogRequest request);
}
