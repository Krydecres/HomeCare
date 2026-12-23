# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

> Cập nhật 2026-12-22: theo xác nhận người dùng, các dòng API-SV06-039..054 (trong đó 042 và 054 Deprecated), NM-0413..0416, DD-0204..0236 và CL-0057 đã được nhập lên Google Sheet. API-SV06-007 roles/query và API-SV06-037 partnerShareBps cũng đã được sửa trên Sheet. Giữ ghi chú lịch sử bên dưới; không còn chờ đồng bộ các mục này.


## Đã đối chiếu Sheet ngày 2026-12-22

- API-SV06-007, 033, 036, 037, 039..054; API-SV08-021..026; API-SV09-010..011 đã được đối chiếu. API-SV09-011 Deprecated vì trùng API-SV08-025.
- NM-0413..0416, DD-0204..0236, CL-0057 và SV09 booking.confirmed đã có trên Sheet. DD-0232 được cập nhật caregiver_account_id.
- OQ-045 vẫn mở về payload cho các consumer TV1.

## Đang chờ đồng bộ (PR #25 – nhánh fix/c3-ownership, TV3) — cập nhật 2026-12-23

- Sheet 11: thêm NM-0430 (ObjectStorageClient), NM-0431 (StubObjectStorageClient), NM-0432 (CareRecordMessagingConfig), NM-0433 (CareRecordEventListener), NM-0434 (NoShowScheduler).
- Sheet 15 (Change_Log): CL-0060 (dưới đây).
- Repo (backend, care-record-service & incident-service): ownership checks requireCareRecipientOwned / requireCaregiverExists trên CarePlanServiceImpl, HealthLogServiceImpl, VisitServiceImpl, VitalThresholdsServiceImpl, IncidentServiceImpl; CaregiverProfileClient trả UUID; CustomerCareRecipientClient (care-context API-SV05-017); ShiftClient (API-SV08-016); InternalClientConfig (connectTimeout cast); CareRecordActor/IncidentActor; IncidentBoardController @AuthenticationPrincipal Jwt jwt + @Valid; IncidentServiceImpl.searchIncidents lọc owner theo status; EkycProvider stub; ObjectStorageClient + stub @Profile("stub") thay hardcode http://localhost:9000/… trong createPhotoUpload; CareRecordMessagingConfig + CareRecordEventListener consumer dispatch.assigned (idempotent theo shiftId, lưu careRecipientId); NoShowScheduler (@Scheduled stub, chưa có logic quét); VitalThresholdsServiceImpl đối chiếu ngưỡng nhưng chưa phát outbox care.vital-alert khi vượt ngưỡng.
- Chưa làm: caregiver-service /internal/v1/caregivers/accounts/{accountId}/id; service token interceptor vào InternalClientConfig; phát outbox care.vital-alert & care.no-show-detected thực tế; integration test (Testcontainers/Docker không có).
