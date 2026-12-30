package vn.homecare.carerecord.service;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;

/** Thực hiện ca: check-in/out, chỉ số, thuốc, ghi chú, ảnh, báo cáo (API-SV10-004→013, 016, 017). */
public interface VisitService {

    VisitResponse enRoute(Jwt jwt, UUID shiftId, EnRouteRequest request);

    void locationPing(Jwt jwt, UUID shiftId, LocationPingRequest request);

    VisitResponse checkIn(Jwt jwt, UUID shiftId, CheckInRequest request);

    vn.homecare.carerecord.dto.response.CheckInCodeResponse getCheckInCode(Jwt jwt, UUID shiftId);

    VisitResponse checkOut(Jwt jwt, UUID visitId, CheckOutRequest request);

    TaskLogResponse updateTaskLog(Jwt jwt, UUID visitId, UpdateTaskLogRequest request);

    VitalSignsResponse recordVitalSigns(Jwt jwt, UUID visitId, RecordVitalSignsRequest request);

    MedicationLogResponse recordMedication(Jwt jwt, UUID visitId, RecordMedicationRequest request);

    vn.homecare.carerecord.dto.response.PresignedUploadResponse createPhotoUpload(
            Jwt jwt, UUID visitId, CreatePhotoUploadRequest request);

    CareNoteResponse createCareNote(Jwt jwt, UUID visitId, CreateCareNoteRequest request);

    VisitReportResponse checkOutReport(Jwt jwt, UUID visitId, CheckOutRequest request);

    VisitResponse refuseService(Jwt jwt, UUID visitId, ServiceRefusalRequest request);

    vn.homecare.carerecord.dto.response.AbuseReportResponse reportAbuse(
            Jwt jwt, UUID visitId, AbuseReportRequest request);

    List<LocationPingResponse> getLocationPings(Jwt jwt, UUID shiftId);

    void handleDispatchAssigned(UUID shiftId, UUID caregiverId, UUID careRecipientId);

    int detectAndMarkNoShows();
}
