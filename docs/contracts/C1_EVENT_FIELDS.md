# Trường payload event mà gói C1 (TV1) đọc – OQ-045

report-service và notification-service đọc event trên exchange `homecare.events` theo kiểu **tolerant reader**:
mỗi trường bên dưới đều **không bắt buộc**; thiếu trường nào thì phần dùng trường đó bị bỏ qua, không lỗi.
Payload chỉ chứa id và giá trị không nhạy cảm (DD-0006). Chủ gói phát event chỉ cần **thêm** các trường này,
không cần sửa gì phía TV1. Thời gian: chuỗi ISO-8601 UTC (`2026-12-01T02:00:00Z`). Tiền: số nguyên VND.

| Routing key (gói phát) | Trường cần | Dùng cho |
|---|---|---|
| `account.registered` (TV1) | `accountId`, `roles[]` | Email chào mừng, đối tượng broadcast, dashboard |
| `account.caregiver-registered`, `account.roles-changed`, `account.new-login`, `account.password-reset`, `account.locked`, `account.deleted` (TV1) | `accountId` (+ `role`, `granted` cho roles-changed) | Thông báo bảo mật, đối tượng broadcast |
| `care-recipient.created` (TV2) | `customerAccountId`, `wardCode` | Đối tượng broadcast theo phường |
| `booking.created` (TV5) | `bookingId`, `bookingCode`, `customerAccountId`, `wardCode`, `careServiceId`, `startTime`, `shiftCount` | Thông báo đặt lịch, dashboard, nhu cầu theo khung giờ |
| `booking.confirmed` (TV5) | `wardCode`, `careServiceId` | Dashboard |
| `booking.cancelled` (TV5) | `bookingId`, `shiftId`, `customerAccountId`, `caregiverAccountId`, `caregiverId`, `cancelledBy` (`CUSTOMER`/`CAREGIVER`/`SYSTEM`), `wardCode`, `careServiceId` | Thông báo hủy, đóng chat, hiệu suất |
| `shift.started` (TV5) | `shiftId`, `bookingId`, `customerAccountId` | "Nhân viên đang tới" |
| `shift.completed` (TV5) | `shiftId`, `caregiverId`, `completedAt`, `wardCode`, `careServiceId` | Đóng chat sau 24h, dashboard, hiệu suất |
| `dispatch.assigned` (TV4) | `shiftId`, `bookingId`, `customerAccountId`, `caregiverAccountId`, `startTime`, `endTime` | Mở chat, cửa sổ gọi ẩn số, thông báo đã ghép |
| `dispatch.no-match` (TV4) | `wardCode`, `careServiceId`, `startTime`, `waitlisted` | Báo cáo thiếu hụt |
| `offer.sent` (TV4) | `offerId`, `caregiverAccountId`, `startTime` | Lời mời nhận ca (có SMS dự phòng) |
| `caregiver.verified` (TV4) | `caregiverId`, `caregiverAccountId`, `wardCode`, `level`, `careServiceIds[]` | Hồ sơ được duyệt, đối tượng broadcast, hiệu suất |
| `caregiver.suspended` (TV4) | `caregiverId`, `caregiverAccountId` | Đối tượng broadcast, hiệu suất |
| `care.checked-in`, `care.checked-out`, `care.report-ready`, `care.vital-alert` (TV3) | `shiftId`, `customerAccountId` | Thông báo trong ca (KHÔNG gửi chỉ số sức khỏe) |
| `care.no-show-detected` (TV3) | `shiftId`, `bookingId`, `customerAccountId`, `careRecipientId`, `caregiverId` | Báo vắng mặt, SMS liên hệ khẩn cấp nếu sống một mình |
| `incident.sos-raised` (TV3) | `incidentId`, `shiftId`, `careRecipientId`, `customerAccountId`, `caregiverAccountId`, `raisedByAccountId`, `priority`, `wardCode` | SOS đa kênh, bảng điều phối `/topic/incidents`, SMS liên hệ khẩn cấp |
| `incident.closed` (TV3) | `caregiverId` (khi sự cố liên quan nhân viên) | Hiệu suất |
| `payment.succeeded`, `payment.failed`, `payment.refunded` (TV5) | `customerAccountId`, `amount`, `wardCode` | Thông báo thanh toán, doanh thu dashboard |
| `review.submitted` (TV2) | `targetType` (`CAREGIVER`), `targetId`, `rating` (1–5) | Hiệu suất nhân viên |
| `audit.recorded` (mọi gói, `AuditEventRecorder`) | `actorId`, `actorRoles[]`, `action`, `resourceType`, `resourceId`, `reason`, `ipHash` | Nhật ký kiểm toán |

## Realtime cho gói khác (OQ-042)

Gói khác **không** tự mở WebSocket. Muốn đẩy realtime thì phát event; notification-service chuyển tiếp:

- `/user/queue/notifications` – thông báo của từng tài khoản (mọi gói, qua event ở trên).
- `/topic/incidents` – SOS mới cho DISPATCHER/ADMIN (từ `incident.sos-raised`).
- `/topic/visits/{shiftId}` – dành cho TV3 (vị trí nhân viên đang tới). Quyền nghe: khách + nhân viên của ca, DISPATCHER/ADMIN.
  TV3 cần thêm routing key (ví dụ `care.location-updated`) vào 09 rồi báo TV1 để nối vào notification-service.
- `/topic/conversations/{shiftId}` – chat trong ca.

Phía web dùng `useRealtime(destination, onMessage)` trong `src/features/notification/api/useRealtime.ts`.
