# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

> Cập nhật 2026-12-22: theo xác nhận người dùng, các dòng API-SV06-039..054 (trong đó 042 và 054 Deprecated), NM-0413..0416, DD-0204..0236 và CL-0057 đã được nhập lên Google Sheet. API-SV06-007 roles/query và API-SV06-037 partnerShareBps cũng đã được sửa trên Sheet. Giữ ghi chú lịch sử bên dưới; không còn chờ đồng bộ các mục này.


## Đã đối chiếu Sheet ngày 2026-12-22

- API-SV06-007, 033, 036, 037, 039..054; API-SV08-021..026; API-SV09-010..011 đã được đối chiếu. API-SV09-011 Deprecated vì trùng API-SV08-025.
- NM-0413..0416, DD-0204..0236, CL-0057 và SV09 booking.confirmed đã có trên Sheet. DD-0232 được cập nhật caregiver_account_id.
- OQ-045 vẫn mở về payload cho các consumer TV1.

## Chờ đồng bộ 2026-12-28 (US-06-004)

- `15_Change_Log!G80:H80` (CL-0084): ghi thêm thời gian tìm kiếm đã cấu hình được và trang khách tự cập nhật trạng thái. Cột H: `In progress; chờ CI của commit cuối và đối chiếu đủ AC trước khi Done.` Bản CSV đã cập nhật; Google Sheets connector trả `INVALID_ARGUMENT` khi ghi/đọc tiếp.
