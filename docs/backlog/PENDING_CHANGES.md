# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

Dùng file này khi AI hoặc thành viên **không sửa trực tiếp được Google Sheet**.
Người điều khiển AI chuyển từng mục lên Sheet, sau đó xóa mục khỏi file này **trước khi merge PR**.

## Mẫu ghi

| Sheet | ID / dòng | Cột | Giá trị cũ | Giá trị mới | Lý do | Người/AI | Ngày |
|---|---|---|---|---|---|---|---|
| 11_Naming_Registry | NM-0xxx | Tên hiện tại | createBooking | placeBooking | Thống nhất thuật ngữ | AI: Cursor (TV2) | 2026-xx-xx |

## Thay đổi đang chờ

| Sheet | ID / dòng | Cột | Giá trị cũ | Giá trị mới | Lý do | Người/AI | Ngày |
|---|---|---|---|---|---|---|---|
| 04_Backlog | US-05-001, US-05-002, US-05-007, US-05-012, US-05-013 | Trạng thái story, Ngày nhận, API ID, Class/Method chính, Test case ID | Chờ duyệt | In progress (đã code xong backend Đợt 1), Ngày nhận 2026-12-11, API-SV08-001→004,009,010,015,016, NM-0243→0251,0357→0365, TC-US-05-001/002/007/012/013 | Bắt đầu code gói C5 Đợt 1 (R-22, R-14) | TV5 + AI: Antigravity | 2026-12-11 |
| 09_Service_Catalog | SV08 (booking-service) | Event phát / Event nhận | - | Thêm `shift.reminder-due` (phát) và `account.deletion-requested` (nhận, OQ-044) | Đồng bộ hợp đồng event | TV5 + AI: Antigravity | 2026-12-11 |
| 10_API_Contract | API-SV08-001→004, 009, 010 | Trạng thái | Proposed | Approved | Đã cài đặt trong booking-service (R-14) | TV5 + AI: Antigravity | 2026-12-11 |
| 10_API_Contract | API-SV08-015 (mới) | Toàn dòng | - | `booking-service \| Internal \| GET \| /internal/v1/bookings/{id} \| Lấy thông tin đơn nội bộ \| - \| InternalBookingResponse \| SYSTEM \| US-05-001, US-10-001 \| BOOKING_NOT_FOUND \| Approved` | Cho payment-service và service khác gọi (R-14) | TV5 + AI: Antigravity | 2026-12-11 |
| 10_API_Contract | API-SV08-016 (mới) | Toàn dòng | - | `booking-service \| Internal \| GET \| /internal/v1/shifts/{id} \| Lấy thông tin ca nội bộ \| - \| InternalShiftResponse \| SYSTEM \| US-05-007, US-08-002 \| SHIFT_NOT_FOUND \| Approved` | Cho care-record-service, dispatch-service, payment-service gọi (R-14) | TV5 + AI: Antigravity | 2026-12-11 |
| 11_Naming_Registry | NM-0357 → NM-0365 (mới) | Toàn dòng | - | Xem 9 dòng cuối trong `docs/backlog/11_Naming_Registry.csv` (trạng thái `Approved`) | Đăng ký toàn bộ tên mới của booking-service (R-10) | TV5 + AI: Antigravity | 2026-12-11 |
| 12_Data_Dictionary | DD-0077 → DD-0089 | Trạng thái | Proposed | Approved (bổ sung cột `quote_id`, `ward_code`, `selected_caregiver_id`, `requires_medical_order`, `payment_expires_at` ở `bookings`; `reschedule_count`, `reminded_24h_at`, `reminded_2h_at` ở `shifts`) | Khớp migration `V202612110001__create_booking_tables.sql` | TV5 + AI: Antigravity | 2026-12-11 |
| 15_Change_Log | CL-0038 (mới) | Toàn dòng | - | `2026-12-11 \| AI \| Antigravity (TV5 điều khiển) \| Repo (booking-service, infra), 04, 09, 10, 11, 12 \| Cài đặt Đợt 1 booking-service (US-05-001, 002, 007, 012, 013) + stub R-37 + unit/security/IT tests \| Bắt đầu code gói C5` | Nhật ký thay đổi backlog (R-24) | TV5 + AI: Antigravity | 2026-12-11 |
| 04_Backlog | US-05-003, 004, 005, 006, 008, 009, 010, 011, 014, 015, 016, US-06-010, US-07-007 | Trạng thái story, API ID, Class/Method chính, Test case ID | Chờ duyệt | Done (backend booking-service Đợt 2 đã pass verify), API-SV08-005→008, 011→014, 017→020, NM-0243→0251, 0366→0369 | Hoàn thành toàn bộ story booking-service Đợt 2 (R-22) | TV5 + AI: Antigravity | 2026-12-11 |
| 09_Service_Catalog | SV08 (booking-service) | Event phát | - | Thêm `shift.caregiver-cancelled`, `waitlist.joined` | Thông báo thay thế nhân viên & thống kê nhu cầu waitlist | TV5 + AI: Antigravity | 2026-12-11 |
| 10_API_Contract | API-SV08-005→008, 011→014 | Trạng thái | Proposed | Approved | Đã cài đặt đầy đủ trong booking-service Đợt 2 (R-14) | TV5 + AI: Antigravity | 2026-12-11 |
| 10_API_Contract | API-SV08-017→020 (mới) | Toàn dòng | - | `GET /api/v1/bookings/{id}/prescriptions` (CUSTOMER/CAREGIVER/DISPATCHER); `POST/DELETE /api/v1/calendar-feeds/tokens` (CAREGIVER); `GET /api/v1/waitlist-entries/me` (CUSTOMER) | Hoàn chỉnh quản lý y lệnh, token .ics và danh sách chờ (R-14) | TV5 + AI: Antigravity | 2026-12-11 |
| 11_Naming_Registry | NM-0366 → NM-0369 (mới) | Toàn dòng | - | Xem 4 dòng cuối `docs/backlog/11_Naming_Registry.csv` (trạng thái `Approved`) | Đăng ký toàn bộ tên mới của booking-service Đợt 2 (R-10) | TV5 + AI: Antigravity | 2026-12-11 |
| 12_Data_Dictionary | DD-0077→0089 | Trạng thái & cột | Proposed | Approved + migration `V202612110002__add_batch2_booking_fields.sql` (`night_rest_available`, các cột mở rộng `waitlist_entries` và `prescriptions`) | Khớp đầy đủ trường Đợt 2 | TV5 + AI: Antigravity | 2026-12-11 |
| 15_Change_Log | CL-0039 (mới) | Toàn dòng | - | `2026-12-11 \| AI \| Antigravity (TV5 điều khiển) \| Repo (booking-service), 04, 09, 10, 11, 12 \| Hoàn thiện Đợt 2 booking-service (định kỳ, dài ngày 24/7, đặt gấp, trông bệnh, hủy/dời/đặt lại, y lệnh, gia hạn, waitlist, .ics) \| Hoàn thành toàn bộ booking-service` | Nhật ký thay đổi backlog (R-24) | TV5 + AI: Antigravity | 2026-12-11 |
| 04_Backlog | US-10-001 → US-10-015 | Trạng thái story, API ID, Class/Method chính | Chờ duyệt | Done (backend payment-service đã pass verify), API-SV11-001→026, NM-0270→0278, 0370→0375 | Hoàn thành toàn bộ backend payment-service Đợt 3 (R-22) | TV5 + AI: Antigravity | 2026-12-11 |
| 10_API_Contract | API-SV11-001 → API-SV11-026 | Trạng thái | Proposed | Approved | Đã cài đặt đầy đủ 26 endpoint payment-service (R-14); thêm `GET /api/v1/bank-accounts/me` (`API-SV11-027`) | TV5 + AI: Antigravity | 2026-12-11 |
| 11_Naming_Registry | NM-0370 → NM-0375 (mới) | Toàn dòng | - | Xem 6 dòng cuối `docs/backlog/11_Naming_Registry.csv` (`Approved`); `NM-0270→0278` chuyển `Approved` | Đăng ký toàn bộ tên mới của payment-service (R-10) | TV5 + AI: Antigravity | 2026-12-11 |
| 12_Data_Dictionary | DD-0109 → DD-0122 | Trạng thái | Proposed | Approved (khớp migration `V202612110001__create_payment_tables.sql`) | Khớp đầy đủ 13 bảng + cột payment-service | TV5 + AI: Antigravity | 2026-12-11 |
| 15_Change_Log | CL-0040 (mới) | Toàn dòng | - | `2026-12-11 \| AI \| Antigravity (TV5 điều khiển) \| Repo (payment-service, infra), 04, 10, 11, 12 \| Cài đặt toàn bộ payment-service (VNPay/MoMo IPN HMAC, escrow, chia tiền 3 phần NV/BV/nền tảng, sổ cái kép, ví, ngân hàng AES, payout/refund duyệt 2 người, đối soát, hóa đơn, báo cáo XLSX) \| Hoàn thành gói backend C5` | Nhật ký thay đổi backlog (R-24) | TV5 + AI: Antigravity | 2026-12-11 |
| 08_Wireframes / 04_Backlog | WF-C-05→C-09, C-15, WF-D-05, WF-N-12, WF-K-01→K-04, WF-P-02 | Trạng thái FE & Route | Đã duyệt (Placeholder) | Đã cài đặt đầy đủ 15 trang React (`BookingWizardPage`..`PartnerRevenuePage`), MSW handlers (`R-37`), gắn route trong `router.tsx` (cần báo TV1 trước 24h theo R-36 khi mở PR) | Hoàn thành toàn bộ Frontend gói C5 | TV5 + AI: Antigravity | 2026-12-11 |
| 15_Change_Log | CL-0041 (mới) | Toàn dòng | - | `2026-12-11 \| AI \| Antigravity (TV5 điều khiển) \| Repo (frontend C5), 08 \| Cài đặt 15 trang React C5 + c5Client + MSW R-37 + Vitest 16/16 + build + eslint \| Hoàn thành toàn bộ gói C5 (BE + FE)` | Nhật ký thay đổi backlog (R-24) | TV5 + AI: Antigravity | 2026-12-11 |
