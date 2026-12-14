# Runbook – nghi ngờ rò rỉ dữ liệu (US-14-007)

Áp dụng khi nghi lộ mật khẩu/phiên đăng nhập, lộ dữ liệu cá nhân hoặc dữ liệu sức khỏe. Người chịu trách nhiệm: TV1
(security lead). Căn cứ: Nghị định 13/2023/NĐ-CP (thông báo Bộ Công an trong 72 giờ khi vi phạm dữ liệu cá nhân).

## 1. Chặn ngay (trong 1 giờ)

1. Admin mở **Nhật ký kiểm toán** (`/admin/audit-logs`, WF-A-07) → khung "Xử lý rò rỉ dữ liệu":
   chọn vai trò bị ảnh hưởng, nhập lý do → **Thu hồi toàn bộ phiên** (API-SV04-025). Mọi tài khoản giữ vai trò đó
   phải đăng nhập lại; thao tác được ghi audit `SESSIONS_REVOKED_BY_ROLE`.
2. Nếu một tài khoản cụ thể bị chiếm: **Quản lý người dùng** (`/admin/users`, WF-A-06) → Khóa tài khoản (đánh dấu
   "sự cố an toàn" nếu là nhân viên để điều phối thay ca).
3. Nếu lộ secret (khóa mã hóa, client secret Keycloak, `WS_TICKET_SECRET`…): tạo giá trị mới trong `.env` của môi
   trường, khởi động lại service liên quan. Đổi `HOMECARE_ENCRYPTION_KEY` cần migrate lại dữ liệu mã hóa – báo TV1.

## 2. Xác định phạm vi (trong 24 giờ)

Trên trang Nhật ký kiểm toán, lọc theo:

- **Người thực hiện** (accountId nghi bị chiếm) + khoảng thời gian → mọi hành động của tài khoản đó.
- **Loại tài nguyên** `CareRecipient` + hành động `*_VIEWED` → ai đã xem hồ sơ sức khỏe (US-14-005).
- **Hành động** `AUDIT_LOG_EXPORTED`, `PERFORMANCE_REPORT_EXPORTED`, `CONVERSATION_VIEWED` → dữ liệu đã bị xuất/xem.

Bấm **Xuất CSV** để lưu bằng chứng (bản xuất cũng được ghi audit). Nhật ký là append-only, không ai sửa/xóa được.

## 3. Thông báo người bị ảnh hưởng (trong 72 giờ)

1. Lập danh sách accountId bị ảnh hưởng từ bước 2.
2. Gửi thông báo hàng loạt (WF-A-08, tab "Thông báo hàng loạt", hoặc API-SV12-009) theo vai trò/phường; với danh sách
   cụ thể thì nhờ TV1 gửi qua notification-service. Mẫu nội dung:

   > **Thông báo an toàn tài khoản HomeCare** – Ngày {ngày}, chúng tôi phát hiện {mô tả ngắn}. Dữ liệu có thể bị ảnh
   > hưởng: {loại dữ liệu}. Chúng tôi đã {biện pháp}. Bạn vui lòng đăng nhập lại và đổi mật khẩu. Liên hệ CSKH {hotline}.

3. Báo cáo cơ quan quản lý theo Nghị định 13/2023 (TV1 + chủ dự án).

## 4. Sau sự cố

Ghi biên bản (nguyên nhân, phạm vi, thời gian phát hiện/xử lý), tạo OQ/issue cho việc sửa gốc, cập nhật runbook này.
