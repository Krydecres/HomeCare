package vn.homecare.carerecord.client;

import java.util.UUID;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import vn.homecare.carerecord.client.dto.ShiftSnapshot;

/** Lấy snapshot ca chăm sóc qua booking-service (API-SV08-016). Gọi GET /internal/v1/shifts/{id}, yêu cầu ROLE_SYSTEM. */
public interface ShiftClient {

    @GetExchange("/internal/v1/shifts/{id}")
    ShiftSnapshot getShift(@PathVariable UUID id);
}
