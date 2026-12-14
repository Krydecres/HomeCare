package vn.homecare.incident.service;

import java.util.UUID;
import vn.homecare.incident.dto.request.StartWelfareCheckRequest;
import vn.homecare.incident.dto.response.WelfareCheckResponse;

/** Kiểm tra an toàn (API-SV14-008). */
public interface WelfareCheckService {

    WelfareCheckResponse startWelfareCheck(StartWelfareCheckRequest request);

    WelfareCheckResponse getWelfareCheck(UUID welfareCheckId);
}
