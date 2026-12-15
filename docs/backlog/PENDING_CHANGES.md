# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

Dùng file này khi AI hoặc thành viên **không sửa trực tiếp được Google Sheet** (R-25).
Người điều khiển AI (TV2) chuyển từng mục lên Sheet trong ngày merge.

## Mẫu ghi

| Sheet | ID / dòng | Cột | Giá trị cũ | Giá trị mới | Lý do | Người/AI | Ngày |
|---|---|---|---|---|---|---|---|
| 11_Naming_Registry | NM-0xxx | Tên hiện tại | createBooking | placeBooking | Thống nhất thuật ngữ | AI: Cursor (TV2) | 2026-xx-xx |

## Thay đổi đang chờ

| Sheet | ID / dòng | Cột | Giá trị cũ | Giá trị mới | Lý do | Người/AI | Ngày |
|---|---|---|---|---|---|---|---|
| 11_Naming_Registry | NM-0261 | — | (trống) | CarePlanController, CarePlanProposalController, VisitController, VisitTaskController, VitalSignController, MedicationController, VisitPhotoController, HealthLogController, LiveVisitController, VitalThresholdController, VitalThresholdsController | Controllers care-record-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0262 | — | (trống) | CarePlanService, VisitService, CheckInService, TaskLogService, VitalSignService, MedicationLogService, VisitPhotoService, CareNoteService, VisitReportService, HealthLogService, VitalThresholdsService, VitalThresholdsServiceImpl, NoShowDetectionScheduler, LocationRetentionScheduler | Services care-record-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0263 | — | (trống) | CarePlan, CarePlanId, CareTask, Visit, TaskLog, VitalSigns, VitalThresholds, VitalThresholdsId, MedicationLog, CareNote, VisitPhoto, VisitReport, LocationPing, CheckInCode, PhotoKind | Entities care-record-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0264 | — | (trống) | CarePlanRepository, CareTaskRepository, VisitRepository, TaskLogRepository, VitalSignsRepository, VitalThresholdsRepository, MedicationLogRepository, CareNoteRepository, VisitPhotoRepository, VisitReportRepository, LocationPingRepository, CheckInCodeRepository | Repositories care-record-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0265 | — | (trống) | UpsertCarePlanRequest, ProposeCarePlanChangeRequest, LocationPingRequest, CheckInRequest, CheckInCodeRequest, EnRouteRequest, UpdateTaskLogRequest, RecordVitalSignsRequest, RecordMedicationRequest, CreatePhotoUploadRequest, CreateCareNoteRequest, CheckOutRequest, HealthLogRequest, ServiceRefusalRequest, AbuseReportRequest, UpdateVitalThresholdsRequest | DTOs request care-record-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0266 | — | (trống) | CarePlanResponse, CarePlanProposalResponse, VisitResponse, CheckInCodeResponse, LocationPingResponse, TaskLogResponse, VitalSignsResponse, MedicationLogResponse, PresignedUploadResponse, CareNoteResponse, VisitReportResponse, LiveVisitResponse, HealthLogResponse, AbuseReportResponse, VitalThresholdsResponse | DTOs response care-record-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0267 | — | (trống) | CarePlanMapper, CarePlanMapperImpl, VisitMapper, VisitMapperImpl, VitalSignMapper, VitalSignsMapper, VitalSignsMapperImpl, MedicationLogMapper, MedicationLogMapperImpl, TaskLogMapper, TaskLogMapperImpl, VisitReportMapper, VisitReportMapperImpl, CareNoteMapper, CareNoteMapperImpl, VitalThresholdsMapper, VitalThresholdsMapperImpl | Mappers care-record-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0268 | — | (trống) | VisitStatus, CheckInMethod, TaskResult, VitalType, AlertLevel, MedicationRoute, CarePlanStatus | Enums care-record-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0269 | — | (trống) | BookingShiftClient, CustomerContextClient, FaceMatchClient | HTTP Clients care-record-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0289 | — | (trống) | SosController, IncidentController, WelfareCheckController, IncidentBoardController, SosService, IncidentService, IncidentPlaybookService, IncidentReportService, WelfareCheckService, EscalationScheduler | Controllers + Services incident-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0290 | — | (trống) | Incident, IncidentAction, IncidentReport, WelfareCheck, IncidentRepository, IncidentActionRepository, IncidentReportRepository, WelfareCheckRepository, IncidentMapper, IncidentActionMapper, WelfareCheckMapper | Entities + Repositories + Mappers incident-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0291 | — | (trống) | RaiseSosRequest, ReportIncidentRequest, IncidentSearchRequest, AddIncidentActionRequest, CloseIncidentRequest, StartWelfareCheckRequest, IncidentResponse, IncidentSummaryResponse, IncidentDetailResponse, IncidentActionResponse, IncidentReportResponse, WelfareCheckResponse | DTOs incident-service | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0292 | — | (trống) | IncidentType, IncidentPriority, IncidentStatus, WelfareCheckStatus | Enums incident-service | AI: Kilo (TV3) | 2026-12-14 |
| 10_API_Contract | — | routes | (trống) | Thêm 11 route C3 vào router.tsx | C3 routes cần TV1 merge | AI: Kilo (TV3) | 2026-12-14 |
| frontend/src/app/layout/navigation.ts | — | CUSTOMER_NAV | 4 mục | Thêm careReport, healthJournal, sos, reportIncident | C3 nav entries | AI: Kilo (TV3) | 2026-12-14 |
| frontend/src/app/layout/navigation.ts | — | CAREGIVER_NAV | 4 mục | Thêm liveShift, sos, reportIncident | C3 nav entries | AI: Kilo (TV3) | 2026-12-14 |
| src/i18n/vi.json | — | nav | 28 keys | Thêm careReport, healthJournal, liveShift, sos, reportIncident | C3 i18n keys | AI: Kilo (TV3) | 2026-12-14 |

| 11_Naming_Registry | NM-0325..NM-0327 | Class-Config/Class-Mapper | (trống) | Đăng ký DemoDataConfig (care-record + incident), IncidentActionMapperImpl, IncidentMapperImpl, WelfareCheckMapperImpl | check-naming pass 100% | AI: Kilo (TV3) | 2026-12-14 |
| 11_Naming_Registry | NM-0413 | Class-Mapper | (trống) | AccountMapperImpl cho identity-service | check-naming pass 100% | AI: Kilo (TV3) | 2026-12-15 |
