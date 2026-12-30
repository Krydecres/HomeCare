# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

> Cập nhật 2026-12-22: theo xác nhận người dùng, các dòng API-SV06-039..054 (trong đó 042 và 054 Deprecated), NM-0413..0416, DD-0204..0236 và CL-0057 đã được nhập lên Google Sheet. API-SV06-007 roles/query và API-SV06-037 partnerShareBps cũng đã được sửa trên Sheet. Giữ ghi chú lịch sử bên dưới; không còn chờ đồng bộ các mục này.


## Đã đối chiếu Sheet ngày 2026-12-22

- API-SV06-007, 033, 036, 037, 039..054; API-SV08-021..026; API-SV09-010..011 đã được đối chiếu. API-SV09-011 Deprecated vì trùng API-SV08-025.
- NM-0413..0416, DD-0204..0236, CL-0057 và SV09 booking.confirmed đã có trên Sheet. DD-0232 được cập nhật caregiver_account_id.
- OQ-045 vẫn mở về payload cho các consumer TV1.

## Chờ đồng bộ 2026-12-28 (US-06-004)

- `15_Change_Log!G80:H80` (CL-0084): ghi thêm thời gian tìm kiếm đã cấu hình được và trang khách tự cập nhật trạng thái. Cột H: `In progress; chờ CI của commit cuối và đối chiếu đủ AC trước khi Done.` Bản CSV đã cập nhật; Google Sheets connector trả `INVALID_ARGUMENT` khi ghi/đọc tiếp.

## Đã đồng bộ 2026-12-28 (US-06-007 / US-07-003, PR #32)

- `06_Open_Questions!A55:J55`: thêm OQ-054, chủ gói TV4 chốt voucher bằng 10% giá ca không tìm được người thay, tối đa 100.000đ, hạn 30 ngày; Admin đổi các mức qua phiên bản chính sách catalog.
- `09_Service_Catalog`: cập nhật SV07, SV08, SV09, SV11, SV12 theo các event `booking.replacement-unfilled`, `catalog.compensation-voucher-issued`, `shift.replacement-started` và listener giấy phép.
- `11_Naming_Registry!A420:M424`: thêm NM-0454..0458 cho event, class, enum, cột mới và key chính sách.
- `12_Data_Dictionary!A188:L189`: thêm DD-0239 cho các cột mới của `dispatch_requests` và DD-0240 cho key chính sách voucher trong `policy_versions.operational_params`.
- `15_Change_Log!A81:I81`: thêm CL-0085. Chưa đổi US-06-007 / US-07-003 sang Done; chỉ cập nhật khi PR đủ AC, CI xanh và đã gộp.

## Đã đồng bộ US-03-002 ngày 2026-12-30

- `10_API_Contract`: thêm API-SV06-068, GET `/api/v1/admin/verifications/{caregiverId}/documents/{documentId}/image`, role ADMIN, liên kết có chữ ký hết hạn 10 phút. Bản CSV đã cập nhật.
- `11_Naming_Registry`: thêm NM-0472 `IdentityImageCipher`, NM-0473 `IdentityImageResponse`. Bản CSV đã cập nhật.
- `15_Change_Log!G87:H87` CL-0090: ghi thêm ảnh CCCD/selfie được mã hóa AES-256-GCM trước khi lưu Garage, Admin xem qua API có chữ ký và phân quyền; trạng thái `Done; PR #58 merged 495304c; CI 10/10`.
- `04_Backlog!V23:AB23` US-03-002 đã chuyển `Done` (TV4, ngày cập nhật 2026-12-30), ghi PR #58 và CI 10/10.

## Chờ đưa lên Sheet (2026-12-30, CI)

- `15_Change_Log`: thêm CL-0091, CL-0092, CL-0093 (nội dung ở `15_Change_Log.csv`).
- `02_Tech_Stack` (dòng Chất lượng / bảo mật) và `04_Backlog` US-15-005 (AC, Class/Method chính, Test): bỏ OWASP Dependency-Check.

## Chờ đưa lên Sheet (2026-12-30, chạy local và trang đặt lịch)

- `15_Change_Log`: thêm CL-0094, CL-0095, CL-0096, CL-0097, CL-0098 (nội dung ở `15_Change_Log.csv`; đánh lại số vì CL-0072..0076 đã được dùng).
- `11_Naming_Registry`: thêm NM-0474 (đánh lại số từ NM-0424).
