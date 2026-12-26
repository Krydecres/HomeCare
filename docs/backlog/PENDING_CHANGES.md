# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

> Cập nhật 2026-12-22: theo xác nhận người dùng, các dòng API-SV06-039..054 (trong đó 042 và 054 Deprecated), NM-0413..0416, DD-0204..0236 và CL-0057 đã được nhập lên Google Sheet. API-SV06-007 roles/query và API-SV06-037 partnerShareBps cũng đã được sửa trên Sheet. Giữ ghi chú lịch sử bên dưới; không còn chờ đồng bộ các mục này.


## Đã đối chiếu Sheet ngày 2026-12-22

- API-SV06-007, 033, 036, 037, 039..054; API-SV08-021..026; API-SV09-010..011 đã được đối chiếu. API-SV09-011 Deprecated vì trùng API-SV08-025.
- NM-0413..0416, DD-0204..0236, CL-0057 và SV09 booking.confirmed đã có trên Sheet. DD-0232 được cập nhật caregiver_account_id.
- OQ-045 vẫn mở về payload cho các consumer TV1.

## 2026-12-26 — US-03-009

- `04_Backlog`, dòng 30, cột V: đổi `US-03-009` từ `In progress` hoặc `Chờ duyệt` sang `Done`.
- Căn cứ: PR #33 đã gộp vào `main` ở commit `4bce1f88a20c8fda6d5cf18a905eae3e196f4277`, CI 10/10 xanh. `VerificationServiceImpl` yêu cầu hoàn thành các khóa đang hoạt động đúng phiên bản trước khi chuyển bệnh viện duyệt. `TrainingServiceImpl` có bài học, câu hỏi và lưu tiến độ theo phiên bản. Test `VerificationServiceImplTest` và `TrainingServiceImplTest` chạy thành công.
- Chưa ghi trực tiếp lên Sheet vì công cụ Google Drive trả `InvalidActionArgumentsError`.
