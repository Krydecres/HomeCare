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
| 04_Backlog | US-15-005 | Trạng thái story | Approved | Done | Đã thêm OWASP Dependency-Check (owasp.yml), check-403-tests.py (ci.yml) và test 403 đủ 127 endpoint (R-39) | TV5 + AI: Antigravity | 2026-12-22 |
| 04_Backlog | US-15-009 | Ghi chú / Ngày cập nhật | Chỉ booking & payment | Đã bổ sung @Profile("demo") cho catalog, identity, customer; sửa DemoIntegrationTest; còn caregiver/care-record chờ TV4/TV3 merge | Cập nhật tiến độ dữ liệu demo các gói đã merge | TV5 + AI: Antigravity | 2026-12-22 |
| 10_API_Contract | API-SV08-021 → API-SV08-026 | Thêm dòng mới | Chưa có | GET no-match-options, POST alternative-slots/{slotId}/select, POST relaxed-search, POST waitlist, GET internal caregiver-profile-access, GET internal caregiver-selection-access | Mở API booking-service theo yêu cầu gói C4 của TV4 | TV5 + AI: Antigravity | 2026-12-22 |
| 11_Naming_Registry | NM-0379 → NM-0381 | Thêm dòng mới | Chưa có | NoMatchService/Impl, RelaxedSearchRequest, AlternativeSlotResponse, NoMatchOptionsResponse, IdentityDemoConfig/DemoAccountSpec, CustomerDemoConfig | Đăng ký tên class/DTO mới (R-10) | TV5 + AI: Antigravity | 2026-12-22 |
| 15_Change_Log | CL-0054 | Thêm dòng mới | Chưa có | Tổng hợp cập nhật US-15-005, US-15-009 và API-SV08-021..026 | Ghi nhật ký thay đổi (R-25) | TV5 + AI: Antigravity | 2026-12-22 |

> Lưu ý R-36: PR này có bổ sung `@WebMvcTest` 403 và `@Profile("demo")` (tách riêng profile demo, không ảnh hưởng cấu hình mặc định/prod) cho `identity-service` (TV1) và `catalog-service`, `customer-service`, `review-service` (TV2) theo phạm vi enabler `US-15-005` và `US-15-009`. Đề nghị TV1/TV2 hậu kiểm; đồng thời TV4 cần đồng bộ `AffiliationContractResponse` (`API-SV06-037`) trước khi merge C4.
