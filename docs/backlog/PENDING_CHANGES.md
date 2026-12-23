# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

> Cập nhật 2026-12-22: theo xác nhận người dùng, các dòng API-SV06-039..054 (trong đó 042 và 054 Deprecated), NM-0413..0416, DD-0204..0236 và CL-0057 đã được nhập lên Google Sheet. API-SV06-007 roles/query và API-SV06-037 partnerShareBps cũng đã được sửa trên Sheet. Giữ ghi chú lịch sử bên dưới; không còn chờ đồng bộ các mục này.


## Đã đối chiếu Sheet ngày 2026-12-22

- API-SV06-007, 033, 036, 037, 039..054; API-SV08-021..026; API-SV09-010..011 đã được đối chiếu. API-SV09-011 Deprecated vì trùng API-SV08-025.
- NM-0413..0416, DD-0204..0236, CL-0057 và SV09 booking.confirmed đã có trên Sheet. DD-0232 được cập nhật caregiver_account_id.
- OQ-045 vẫn mở về payload cho các consumer TV1.

## TV4 — US-03-006 (2026-12-23)

- `04_Backlog`: chuyển US-03-006 sang `In progress` (TV4). Chưa chuyển Done: cần đối chiếu quy trình Admin từ chối hồ sơ có án tích liên quan hoặc bệnh truyền nhiễm đang tiến triển và nhắc nộp lại định kỳ.
- `15_Change_Log`: thêm CL-0068 về kiểm tra ngày cấp trong 6 tháng và hạn nộp lại tối đa 12 tháng từ ngày cấp. PR sẽ ghi sau khi test đầy đủ.
