# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

Dùng file này khi AI hoặc thành viên **không sửa trực tiếp được Google Sheet** (R-25).
Người điều khiển AI (TV2) chuyển từng mục lên Sheet trong ngày merge.

## Mẫu ghi

| Sheet | ID / dòng | Cột | Giá trị cũ | Giá trị mới | Lý do | Người/AI | Ngày |
|---|---|---|---|---|---|---|---|
| 11_Naming_Registry | NM-0xxx | Tên hiện tại | createBooking | placeBooking | Thống nhất thuật ngữ | AI: Cursor (TV2) | 2026-xx-xx |

## Thay đổi đang chờ (Gói C2 – TV2, nhánh `feat/c2-tv2-package`)

| Sheet | ID / dòng | Cột | Giá trị cũ | Giá trị mới | Lý do | Người/AI | Ngày |
|---|---|---|---|---|---|---|---|
| 04_Backlog | 33 story có `Người nhận = TV2` (`US-02-001→012`, `US-04-001→008`, `US-12-001→007`, `US-13-006`, `US-13-008`, `US-14-005`, `US-15-011`, `US-15-012`, `US-15-014`) | Trạng thái story, Ngày nhận, Cập nhật lần cuối | Chờ duyệt / Approved / In progress | `Done` (`2026-12-03`) | Hoàn thành toàn bộ code + test gói C2 theo phân công ngày 26/11 | TV2 + AI: Antigravity | 2026-12-03 |
| 10_API_Contract | `API-SV05-018→024`, `API-SV07-020→025`, `API-SV08-015` (R-37), `API-SV13-009→014` | Dòng mới | - | `Approved` (chi tiết đã ghi sẵn trong `docs/backlog/10_API_Contract.csv`) | Khai báo bù endpoint GET/DELETE phụ trợ của C2 và hợp đồng nội bộ `API-SV08-015` theo R-14 / R-37 | TV2 + AI: Antigravity | 2026-12-03 |
| 11_Naming_Registry | `NM-0401→0412` | Dòng mới | - | `Approved` / `Implemented` (chi tiết đã ghi sẵn trong `docs/backlog/11_Naming_Registry.csv`) | Đăng ký 41 tên class/record/client/event mới ở 3 service C2 + hook PWA/React theo R-10 (dùng dải `NM-0401+` tránh trùng C1) | TV2 + AI: Antigravity | 2026-12-03 |
| 11_Naming_Registry | `NM-0131→0134`, `NM-0145→0147`, `NM-0151`, `NM-0173`, `NM-0176→0178`, `NM-0182`, `NM-0201`, `NM-0218→0225`, `NM-0235→0242`, `NM-0285→0288`, `NM-0310→0313` | Trạng thái | Approved / Renamed | `Implemented` | Đã cài đặt xong trong backend & frontend gói C2 | TV2 + AI: Antigravity | 2026-12-03 |
| 12_Data_Dictionary | `DD-0201→0203` | Dòng mới | - | `Approved` (`service_area_waitlists`, `promotion_usages`, `shift_access_grants`, `completed_shifts`) | Bảng phụ trợ cho waitlist khu vực, lượt dùng mã giảm giá, khung 24h ca và read model ca hoàn thành (R-14) | TV2 + AI: Antigravity | 2026-12-03 |
| 15_Change_Log | `CL-0050` | Dòng mới | - | Ghi nhật ký hoàn thiện gói C2 (33 story) | Theo R-24 | TV2 + AI: Antigravity | 2026-12-03 |
