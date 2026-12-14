package vn.homecare.carerecord.service;

import java.util.List;
import java.util.UUID;
import vn.homecare.carerecord.dto.request.*;
import vn.homecare.carerecord.dto.response.*;

/** Thực hiện ca: check-in/out, chỉ số, thuốc, ghi chú, ảnh, báo cáo (API-SV10-004→013, 016, 017). */
public interface VisitService {

    VisitResponse enRoute(UUID shiftId, EnRouteRequest request);

    void locationPing(UUID shiftId, LocationPingRequest request);

    VisitResponse checkIn(UUID shiftId, CheckInRequest request);

    vn.homecare.carerecord.dto.response.CheckInCodeResponse getCheckInCode(UUID shiftId);

    VisitResponse checkOut(UUID visitId, CheckOutRequest request);

    TaskLogResponse updateTaskLog(UUID visitId, UpdateTaskLogRequest request);

    VitalSignsResponse recordVitalSigns(UUID visitId, RecordVitalSignsRequest request);

    MedicationLogResponse recordMedication(UUID visitId, RecordMedicationRequest request);

    vn.homecare.carerecord.dto.response.PresignedUploadResponse createPhotoUpload(
            UUID visitId, CreatePhotoUploadRequest request);

    CareNoteResponse createCareNote(UUID visitId, CreateCareNoteRequest request);

    VisitReportResponse checkOutReport(UUID visitId, CheckOutRequest request);

    VisitResponse refuseService(UUID visitId, ServiceRefusalRequest request);

    vn.homecare.carerecord.dto.response.AbuseReportResponse reportAbuse(UUID visitId, AbuseReportRequest request);

    List<LocationPingResponse> getLocationPings(UUID shiftId);
}
