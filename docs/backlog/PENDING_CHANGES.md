# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

Dùng file này khi AI hoặc thành viên **không sửa trực tiếp được Google Sheet** (R-25).
Người điều khiển AI (TV2) chuyển từng mục lên Sheet trong ngày merge.

## Mẫu ghi

| Sheet | ID / dòng | Cột | Giá trị cũ | Giá trị mới | Lý do | Người/AI | Ngày |
|---|---|---|---|---|---|---|---|
| 11_Naming_Registry | NM-0xxx | Tên hiện tại | createBooking | placeBooking | Thống nhất thuật ngữ | AI: Cursor (TV2) | 2026-xx-xx |

## Thay đổi đang chờ

_(Trống – các mục của TV5 đã được cập nhật trực tiếp lên Google Sheet ngày 2026-12-22, xem CL-0054.)_

> Lưu ý R-36: PR này có bổ sung `@WebMvcTest` 403 và `@Profile("demo")` (tách riêng profile demo, không ảnh hưởng cấu hình mặc định/prod) cho `identity-service` (TV1) và `catalog-service`, `customer-service`, `review-service` (TV2) theo phạm vi enabler `US-15-005` và `US-15-009`. Đề nghị TV1/TV2 hậu kiểm; đồng thời TV4 cần đồng bộ `AffiliationContractResponse` (`API-SV06-037`) trước khi merge C4.
Các mục đặt tên của C3 (TV3) đã được đồng bộ lên Google Sheet ngày 2026-12-22, xem CL-0055.
