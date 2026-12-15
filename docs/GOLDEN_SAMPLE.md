# GOLDEN SAMPLE — Mẫu chuẩn luồng End-to-End HomeCare (`US-15-011`)

Tài liệu này mô tả luồng mẫu chuẩn **`US-02-001` – Tạo & quản lý hồ sơ người được chăm sóc** xuyên suốt từ Web React qua `api-gateway` (BFF) xuống `customer-service`, PostgreSQL (Flyway + mã hóa AES-256-GCM) và Transactional Outbox (`care-recipient.created`, `audit.recorded`). Mọi thành viên và công cụ AI tham khảo mẫu này theo quy tắc **`R-33`**.

---

## 1. Kiến trúc luồng mẫu (`US-02-001`)

```
CareRecipientListPage / CareRecipientFormPage (WF-C-02, WF-C-03)
  │  useCareRecipients / useCreateCareRecipient (TanStack Query + openapi-fetch)
  ▼
api-gateway (:8080, BFF: cookie phiên HttpOnly HC_SESSION + XSRF-TOKEN → TokenRelay JWT)
  ▼
customer-service (:8082, vn.homecare.customer)
  ├── controller/CareRecipientController.java    (@Valid + @PreAuthorize, không gọi Repository, không lộ Entity)
  ├── service/CareRecipientService.java          (interface tại package gốc .service)
  ├── service/impl/CareRecipientServiceImpl.java (@Transactional chỉ đặt ở đây; nghiệp vụ + Outbox + Audit)
  ├── mapper/CareRecipientMapper.java            (MapStruct componentModel = "spring", Entity → Java record DTO)
  ├── dto/request/CreateCareRecipientRequest.java (Java record + Bean Validation)
  ├── dto/response/CareRecipientResponse.java     (Java record, che PII qua PiiMasker)
  ├── entity/CareRecipient.java                  (@MappedSuperclass UUIDv7 + version; cột *_enc dùng EncryptedStringConverter)
  ├── repository/CareRecipientRepository.java     (Spring Data JPA trên schema riêng `customer`)
  └── db/migration/V202612030001__create_customer_tables.sql (Flyway, ddl-auto=validate, timestamptz UTC)
```

---

## 2. Giải thích từng file mẫu Backend (`backend/customer-service`)

| File | Quy tắc áp dụng | Lý do thiết kế |
|---|---|---|
| `entity/CustomerBaseEntity.java` | `R-18`, `DD-0001..0003` | Sinh khóa chính `UuidV7` tại ứng dụng, tự động gắn `created_at` / `updated_at` kiểu `Instant` (UTC) và `@Version` chống ghi đè đồng thời. |
| `entity/CareRecipient.java` & `HealthProfile.java` | `R-17`, `DD-0033` | Dữ liệu nhạy cảm (`*_enc`: bệnh nền, dị ứng, thuốc, số BHYT, SĐT) gắn `@Convert(converter = EncryptedStringConverter.class)` (AES-256-GCM). |
| `dto/request/CreateCareRecipientRequest.java` | `R-06`, `R-17` | Dùng Java `record` bất biến kết hợp `@NotBlank`, `@PastOrPresent`, `@Pattern`; không dùng kiểu nguyên thủy cho trường tùy chọn để tránh lỗi Jackson 3 khi JSON khuyết trường. |
| `dto/response/CareRecipientResponse.java` | `R-06`, `R-17` | Không import bất kỳ class/enum nào từ `.entity` để đảm bảo `HomecareArchitectureRules.CONTROLLER_NOT_USE_ENTITY` luôn xanh. |
| `mapper/CareRecipientMapper.java` | `R-06` | MapStruct sinh code lúc biên dịch (`-Amapstruct.defaultComponentModel=spring`), không map thủ công lặp lại. |
| `service/impl/CareRecipientServiceImpl.java` | `R-05`, `R-09`, `US-14-005` | Đặt `@Transactional`, kiểm tra quyền theo quan hệ giám hộ và cửa sổ ca `[-24h, +24h]`, ghi `OutboxEventRecorder` (`care-recipient.created`) và `AuditEventRecorder` (`audit.recorded`) trong cùng giao dịch DB. |
| `client/CatalogLookupClient.java` + `StubCatalogLookupClient.java` | `R-07`, `R-37` | Khai báo `@HttpExchange` gọi service khác qua Eureka kèm service account; bản `Stub*` chỉ bật với `@Profile("stub")` khi chạy độc lập trên máy cá nhân. |
| `ArchitectureTest.java` | `R-02..R-07`, `R-34` | Kế thừa `HomecareArchitectureRules` từ `homecare-common` (`test-jar`) cưỡng chế phân tầng, tên lớp và `@PreAuthorize` trên mọi endpoint. |
| `controller/CustomerSecurityTest.java` | `R-35` | Kiểm thử `@WebMvcTest` xác minh `401` khi chưa đăng nhập và `403` cho mọi role không được phép theo `13_RBAC`. |
| `it/CustomerIntegrationTest.java` | `R-20` | Kiểm thử tích hợp bằng Testcontainers (`postgis/postgis:17-3.5`) xác minh Flyway, dữ liệu mã hóa thật trên đĩa (`v1:...`) và bản ghi trong `outbox_events`. |

---

## 3. Giải thích từng file mẫu Frontend (`frontend/src/features/care-recipient`)

| File | Quy tắc áp dụng | Lý do thiết kế |
|---|---|---|
| `api/useCareRecipients.ts` | `R-19`, `R-21`, `NM-0313` | Chỉ gọi qua `apiClient` (`openapi-fetch` cùng domain với BFF cookie + header `X-XSRF-TOKEN`) bọc trong TanStack Query (`useQuery` / `useMutation`). |
| `pages/CareRecipientListPage.tsx` (`WF-C-02`) | `R-13`, `R-32`, `UI-15` | Ghi `// WF-C-02` ở đầu file; chỉ dùng component trong `src/shared/ui` và token `--hc-*`; hiển thị đủ trạng thái `HcLoading`, `HcErrorState`, `HcEmptyState` (`UI-30`); tương thích `1440×900` & `390×844`. |
| `pages/CareRecipientFormPage.tsx` (`WF-C-03`) | `R-17`, `R-21`, `R-32` | Form nhiều tab dùng React Hook Form + Zod, chuỗi lấy từ `src/i18n/vi.json`, không lưu dữ liệu sức khỏe vào `localStorage`/`IndexedDB`. |

---

## 4. Template khởi tạo nhanh (`R-33`)

- **Backend**: xem `backend/_template-service/README.md` (cấu trúc chuẩn 14 package con của một service Spring Boot SOA).
- **Frontend**: xem `frontend/src/features/_template/README.md` (cấu trúc chuẩn một feature React).
