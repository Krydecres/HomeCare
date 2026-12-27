# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

## US-06-008 (TV4, 2026-12-27)

- `04_Backlog`: nhận US-06-008, đổi `Trạng thái story` thành `In progress`. Dùng WF-C-05, WF-C-14; API-SV09-007/008. Bổ sung API-SV09-012 để khách xem trạng thái lời mời đã chọn. Google Sheets connector hiện lỗi nên cần đồng bộ dòng này lên Sheet trong ngày.
- `10_API_Contract`: thêm API-SV09-012 như bản CSV (GET trạng thái lời mời đã chọn, CUSTOMER).
- `11_Naming_Registry`: thêm NM-0446 `CustomerCaregiverSelection` như bản CSV.
- `15_Change_Log`: thêm CL-0081 như bản CSV.

> Cập nhật 2026-12-22: theo xác nhận người dùng, các dòng API-SV06-039..054 (trong đó 042 và 054 Deprecated), NM-0413..0416, DD-0204..0236 và CL-0057 đã được nhập lên Google Sheet. API-SV06-007 roles/query và API-SV06-037 partnerShareBps cũng đã được sửa trên Sheet. Giữ ghi chú lịch sử bên dưới; không còn chờ đồng bộ các mục này.


## Đã đối chiếu Sheet ngày 2026-12-22

- API-SV06-007, 033, 036, 037, 039..054; API-SV08-021..026; API-SV09-010..011 đã được đối chiếu. API-SV09-011 Deprecated vì trùng API-SV08-025.
- NM-0413..0416, DD-0204..0236, CL-0057 và SV09 booking.confirmed đã có trên Sheet. DD-0232 được cập nhật caregiver_account_id.
- OQ-045 vẫn mở về payload cho các consumer TV1.
