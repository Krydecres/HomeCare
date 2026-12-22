# PENDING_CHANGES — Thay đổi backlog chờ đưa lên Google Sheet

> Cập nhật 2026-12-22: theo xác nhận người dùng, các dòng API-SV06-039..054 (trong đó 042 và 054 Deprecated), NM-0413..0416, DD-0204..0236 và CL-0057 đã được nhập lên Google Sheet. API-SV06-007 roles/query và API-SV06-037 partnerShareBps cũng đã được sửa trên Sheet. Giữ ghi chú lịch sử bên dưới; không còn chờ đồng bộ các mục này.


## TV4 sau khi cập nhật main C3 (2026-12-22)

- `11_Naming_Registry`: cập nhật NM-0414 với `CaregiverDocumentsPage`, `CaregiverSkillTestPage`, `PartnerStaffPage`, `PartnerRoleChangeRequestsPage`. Cập nhật NM-0415 với `BookingConfirmedEvent`, `ConfirmedShiftPayload`, `CareContextClient`, `CareContextClientStub`, `CareContextView`. NM-0417 thuộc C3, không dùng cho TV4. Các tên đã được thêm vào CSV cục bộ; cần đồng bộ lên Google Sheet.
- `09_Service_Catalog` SV09: consumer `booking.confirmed` đã được nối RabbitMQ queue `dispatch.booking.confirmed`, dùng API-SV05-017 và API-SV07-019 để lấy ngữ cảnh, yêu cầu dịch vụ rồi ghép từng ca.
- `10_API_Contract` API-SV06-037: `AffiliationContractResponse` đã đổi JSON field sang `partnerShareBps` cùng các trường payment-service yêu cầu. Cần ghi thay đổi hợp đồng và thông báo TV5 theo R-36 trước khi merge.
- `15_Change_Log`: ghi merge main `3b67029` vào C4, hai trang đối tác, menu nhân viên, consumer `booking.confirmed`, DTO payment và 64 test 403.

Dùng file này khi AI hoặc thành viên **không sửa trực tiếp được Google Sheet**.
Người điều khiển AI chuyển từng mục lên Sheet, sau đó xóa mục khỏi file này **trước khi merge PR**.

## Mẫu ghi

| Sheet | ID / dòng | Cột | Giá trị cũ | Giá trị mới | Lý do | Người/AI | Ngày |
|---|---|---|---|---|---|---|---|
| 11_Naming_Registry | NM-0xxx | Tên hiện tại | createBooking | placeBooking | Thống nhất thuật ngữ | AI: Cursor (TV2) | 2026-xx-xx |

## Thay đổi đang chờ

### Bổ sung TV4 sau rà soát tích hợp

- `10_API_Contract`: API-SV06-007 dùng POST `/api/v1/caregivers/me/tests/{testCode}/attempts` với query `sessionId` bắt buộc. API-SV06-039..054 đã thêm từng dòng Approved vào CSV cục bộ, chờ đồng bộ Google Sheet.
- `12_Data_Dictionary`: DD-0204..0236 đã thêm 33 bảng TV4 vào CSV cục bộ theo Flyway, gồm `dispatch_preferences`. Mục cũ DD-0204..0235 thiếu bảng này.
- `11_Naming_Registry`: NM-0413..0416 đã có trong CSV cục bộ, vẫn chờ đồng bộ Google Sheet.
- `15_Change_Log`: cần ghi bản sửa route 17 trang TV4, API-SV06-007, test tích hợp PostgreSQL và test 403.
- R-35/R-36: `frontend/src/app/router.tsx` đã gắn route TV4 dưới guard role hiện có. TV1 sở hữu file này và cần được báo, review luồng cấp role CAREGIVER trước khi merge. Không thay đổi logic cấp role trong lần sửa này.
- TV5: API-SV08-021..024 cho không có nhân viên, giờ thay thế, tìm lại và xác minh quyền xem hồ sơ vẫn cần booking-service cài đặt theo hợp đồng. Stub TV4 từ chối truy cập khi TV5 chưa có API.

| Sheet | ID / dòng | Cột | Giá trị cũ | Giá trị mới | Lý do | Người/AI | Ngày |
|---|---|---|---|---|---|---|---|
| 10_API_Contract | API-SV09-010 (đề xuất) | Method / Path / DTO / Role | Chưa có | POST `/internal/v1/dispatch-requests`; request `CreateDispatchRequest`; response `DispatchRequestResponse`; `SYSTEM`, chỉ `azp=booking-service` | Booking cần khởi tạo/tái khởi tạo tìm nhân viên theo R-37; API chưa có trong export hiện tại | AI: Codex (TV4) | 2026-12-11 |
| 10_API_Contract | API-SV09-011 (đề xuất) | Method / Path / DTO / Role | Chưa có | GET `/internal/v1/bookings/{bookingId}/caregiver-selection-access?accountId={accountId}`; response boolean; `SYSTEM`, chỉ `azp=dispatch-service` | Dispatch cần kiểm tra quyền chọn nhân viên thủ công, không tin accountId từ caller | AI: Codex (TV4) | 2026-12-11 |
| 10_API_Contract | API-SV08-024 (đề xuất cho TV5; sau API-SV08-020 đã Approved) | Method / Path / DTO / Role | Chưa có | GET `/internal/v1/bookings/{bookingId}/caregiver-profile-access?accountId={accountId}&caregiverId={caregiverId}`; response boolean; `SYSTEM`, chỉ `azp=caregiver-service` | Public profile phải xác minh booking thuộc khách và caregiver được gợi ý/đã giao; caregiver-service từ chối nếu response false hoặc booking-service lỗi | AI: Codex (TV4) | 2026-12-15 |
| 10_API_Contract | API-SV06-039..042 (đề xuất; tiếp sau 038) | Method / Path / DTO / Role | Chưa có | POST `/api/v1/caregivers/admin/tests`; GET `/api/v1/caregivers/tests`; POST `/api/v1/caregivers/me/tests/{testCode}/sessions`; POST `/api/v1/caregivers/me/tests/sessions/{sessionId}/submit` | Ngân hàng bài kiểm tra, phiên có hạn nộp và chấm điểm | AI: Codex (TV4) | 2026-12-11 |
| 10_API_Contract | API-SV06-043..047 (đề xuất) | Method / Path / DTO / Role | Chưa có | GET `/api/v1/caregivers/me/interview-slots`; POST `/api/v1/caregivers/me/interviews`; GET/POST `/api/v1/admin/interviews`, `/api/v1/admin/interview-slots`, `/api/v1/admin/interviews/{interviewId}/rubric` | Đặt lịch phỏng vấn, admin mở khung giờ và lưu rubric 4 tiêu chí | AI: Codex (TV4) | 2026-12-11 |
| 10_API_Contract | API-SV06-048..051 (đề xuất) | Method / Path / DTO / Role | Chưa có | GET `/api/v1/caregivers/training-courses`; GET `/api/v1/caregivers/me/training-courses/{courseCode}`; POST `/api/v1/caregivers/me/training-courses/{courseCode}/lessons/{lessonId}/completion`; POST `/api/v1/caregivers/admin/training-courses` | Khóa đào tạo theo phiên bản và tiến độ học từng bài | AI: Codex (TV4) | 2026-12-11 |
| 10_API_Contract | API-SV06-052..053 (đề xuất) | Method / Path / DTO / Role | Chưa có | POST `/api/v1/caregivers/me/appeals`; POST `/api/v1/admin/caregivers/appeals/{appealId}/decision` | Nộp và xử lý kháng nghị, một lần trong 14 ngày, người xét khác người ra quyết định | AI: Codex (TV4) | 2026-12-11 |
| 10_API_Contract | API-SV06-054 (đề xuất) | Method / Path / DTO / Role | Chưa có | POST `/api/v1/admin/verifications/{caregiverId}/checks` | Ghi checklist eKYC, giấy phép, kinh nghiệm, LLTP, sức khỏe, kỹ năng, đào tạo, phỏng vấn và ngân hàng | AI: Codex (TV4) | 2026-12-11 |
| 10_API_Contract | API-SV06-033 (đề xuất sửa) | Query / Role / authorization | `CUSTOMER, DISPATCHER`; chưa có query | Bắt buộc `bookingId` query; chỉ `CUSTOMER` trên public route; kiểm tra booking-service ownership và caregiver được gợi ý/đã giao trước khi trả hồ sơ. Dispatcher dùng quyền nội bộ/service account | Ngăn khách dò caregiverId để xem hồ sơ không liên quan | AI: Codex (TV4) | 2026-12-15 |
| 10_API_Contract | API-SV08-021..022 (đề xuất cho TV5; sau API-SV08-020 đã Approved) | Method / Path / DTO / Role | Chưa có | GET `/api/v1/bookings/{bookingId}/no-match-options`; POST `/api/v1/bookings/{bookingId}/alternative-slots/{slotId}/select`. Waitlist dùng API-SV08-014 POST `/api/v1/waitlist-entries` đã Approved; UI cần gửi `JoinWaitlistRequest` | Page WF-C-16 cần giờ thay thế, danh sách chờ 15 phút và chọn giờ mới; booking-service thuộc TV5 | AI: Codex (TV4) | 2026-12-16 |
| 10_API_Contract | API-SV08-023 (đề xuất cho TV5; sau API-SV08-020 đã Approved) | Method / Path / DTO / Role | Chưa có | POST `/api/v1/bookings/{bookingId}/relaxed-search`; request `RelaxedSearchRequest` (`relaxGenderPreference`, `acceptNewCaregivers`) | Khách chủ động nới tiêu chí mềm rồi yêu cầu tìm lại; hard filter không được nới theo R-15/US-06-004 | AI: Codex (TV4) | 2026-12-16 |
| 09_Service_Catalog + OQ-045 | SV06 / SV09 | Event produce/consume | Thiếu một số routing key và payload schema | Bổ sung routing key mới `caregiver.medical-license-expired`, `partner.license-expiring`, `partner.license-expired`; payload implementation hiện tại và các trường OQ-045 chưa có được ghi ở `docs/contracts/TV4_EVENT_FIELDS.md`. Workbook không có tab `18_Event_Contract` (tab 18 hiện là `18_Code_Packages`) | Sheet 09 chỉ liệt kê tên event; OQ-045 còn mở về các trường cho consumer TV1. Không tự suy diễn thông tin không có trong service/API nguồn | AI: Codex (TV4) | 2026-12-16 |
| 11_Naming_Registry | NM-0413..0416 | Tên hiện tại / loại / service / package / mô tả / story / trạng thái | Chưa có | NM-0413: 8 service interface/implementation caregiver; NM-0414: Java type caregiver còn thiếu (55 tên); NM-0415: Java type dispatch còn thiếu (18 tên); NM-0416: routing key `caregiver.medical-license-expired`, `partner.license-expiring`, `partner.license-expired`; Approved, owner TV4; đã thêm vào CSV | Hoàn thiện đăng ký theo R-10 và check-naming; không thể ghi trực tiếp Google Sheet ở phiên này | AI: Codex (TV4) | 2026-12-16 |
| 12_Data_Dictionary | DD-0204..0229 (đề xuất; sau DD-0203 hiện có) | Bảng, schema, columns, types, constraints | Chưa có | caregiver tables: `caregivers`, `verification_documents`, `verification_checks`, `work_histories`, `caregiver_skills`, `test_attempts`, `weekly_availabilities`, `availability_exceptions`, `leave_requests`, `work_areas`, `urgent_availabilities`, `partner_organizations`, `partner_contracts`, `partner_approvers`, `partner_approval_votes`, `staff_affiliations`, `role_change_requests`, `caregiver_suspensions`, `interview_slots`, `caregiver_interviews`, `caregiver_appeals`, `verification_references`, `caregiver_tests`, `caregiver_test_sessions`, `caregiver_training`, `training_courses`; column-level definitions must be copied from `V202612110001__create_caregiver_domain.sql` and corrective migrations | DD-0144..0148 are already used by report/notification; highest existing ID is DD-0203. Caregiver domain includes encrypted PII, one-time votes and test content versions | AI: Codex (TV4) | 2026-12-16 |
| 12_Data_Dictionary | DD-0230..0235 (đề xuất) | Bảng, schema, columns, types, constraints | Chưa có | dispatch tables: `dispatch_requests`, `shift_offers`, `caregiver_snapshots`, `busy_slots`, `caregiver_match_locks`, `manual_assignments`; column-level definitions must be copied from `V202612110001__create_dispatch_domain.sql` and corrective migration | Dispatch storage is isolated in schema `dispatch`; no cross-schema foreign keys | AI: Codex (TV4) | 2026-12-16 |
| 15_Change_Log | Dòng tiếp theo | Thay đổi code TV4 | Chưa có | Thêm domain caregiver/dispatch, service APIs, React feature pages, Supabase roles/schemas and Flyway migrations; 2026-12-15 | Ghi nhận thay đổi cùng code | AI: Codex (TV4) | 2026-12-15 |

### Còn chờ trước khi merge / tuyên bố hoàn tất TV4

- Đồng bộ API-SV06-039..054, API-SV08-021..024, API-SV09-010..011, naming NM-0413..0416, DD-0204..0235, SV06 routing key và Change Log lên Google Sheet; tài khoản trình duyệt hiện chưa đăng nhập nên chỉ đọc được workbook export, không thể ghi. Đã đối chiếu workbook: API-SV08-015..020 đã được TV5 dùng (020 là GET danh sách chờ; POST chờ đã có ở API-SV08-014), DD-0144..0148 đã có, DD-0201..0203 đã có, và tab 18 tên `18_Code_Packages`.
- OQ-045 đã có trong Sheet `06_Open_Questions` và vẫn `Mở`; `docs/contracts/TV4_EVENT_FIELDS.md` ghi payload TV4 hiện tại cùng chỗ thiếu so với các consumer fields của OQ-045.
- G1/G5 cần xác nhận các UI pages tuân thủ đúng tokens/labels và rà UX; các feature page TV4 hiện chưa có route trong `frontend/src/app` vì khu vực đó thuộc TV1.
- TV1 phải review luồng duyệt bệnh viện / cấp-gỡ CAREGIVER theo R-35 trước merge (security core); test với Keycloak và email/MFA thực tế vẫn cần integration của identity-service.
- Booking-service (TV5) phải triển khai API-SV08-021..024 và API-SV09-010..011; clients đang dùng R-37 contract/stub, production workflow phụ thuộc service kia.
- OQ-030 trong CSV đang `Đã trả lời` theo phương án đề xuất nhưng còn ghi chú cần xác minh thời hạn theo luật; retention GPS 7 ngày vẫn cần chủ backlog xác nhận, chưa tự đặt chính sách.
- Backend caregiver/dispatch và dependency `homecare-common` biên dịch được bằng JDK 25. `clean test -Dtest=!*IntegrationTest` pass: common 32, caregiver 12, dispatch 12; toàn bộ 3 ArchitectureTest pass. Testcontainers `OutboxIntegrationTest` không chạy được vì máy không có Docker daemon; không xem đây là CI xanh.
- Frontend typecheck, ESLint và Prettier `--check` pass sau khi dùng `useWatch` trong `CaregiverOnboardingPage`. Vitest: 90 pass / 2 fail ở test C2 (`AdminAndDisputeC2Pages`, `CustomerC2Pages`) do route còn loading/không tìm nội dung; 19 test files pass, 2 fail. Đây là khu vực C2/TV2, cần chủ gói xem xét. Playwright chưa chạy; chưa có CI xanh toàn frontend.
- Backend subset không cần Docker pass: common 32, caregiver 14 (gồm 2 unit assertions cho `PartnerOrganizationServiceImpl`), dispatch 13 (gồm test HTTP caller bị từ chối); tổng 59. Còn thiếu unit tests cho các `ServiceImpl` khác (18 lớp); đây vẫn là hạng mục bắt buộc trước khi tuyên bố CI xanh.
- `infra/.env` chứa credential thật và bị git-ignore; tuyệt đối không commit. Supabase `public` không bị thay đổi; schemas `caregiver`/`dispatch` và role riêng đã migrate, Flyway current lần lượt v202612150003/v202612150001.

Gói C2 đã đồng bộ các mục riêng lên Sheet ngày 2026-12-14 (CL-0050, CL-0051); các mục TV4 bên trên vẫn chờ đồng bộ.
- Kiểm tra bổ sung 2026-12-16: `mvn clean test-compile -DskipTests` toàn reactor 17 module SUCCESS (JDK 25; compile main + test sources). Frontend `tsc -b --noEmit`, ESLint và Prettier check PASS; Vite production build PASS (1109 modules; còn cảnh báo chunk 1.085 MB > 500 kB).
- Kiểm tra test backend chọn lọc: `mvn -pl caregiver-service,dispatch-service -am test -Dtest=!*IntegrationTest -Dsurefire.failIfNoSpecifiedTests=false` PASS: common 32, caregiver 14, dispatch 13 (59 tests). Integration tests chưa chạy được vì môi trường không có Docker daemon; tổng 18 ServiceImpl còn thiếu unit test theo checklist.
- Frontend Vitest: 90 passed, 2 failed trong 2 file C2 của TV2 (`CustomerC2Pages`, `AdminAndDisputeC2Pages`); chưa sửa vì thuộc gói TV2. Playwright chưa chạy. Vì vậy CI chưa xanh/TV4 chưa đủ điều kiện tự merge theo R-39.

- Đối chiếu branch TV1 (`origin/feat/c1-tv1-package`, d2182534): IdentityRoleClient của TV4 khớp API-SV04-020/021; TV1 khóa `azp=caregiver-service`, phù hợp luồng bệnh viện duyệt. Đối chiếu branch TV5 (`origin/feat/c5-tv5-package`, a2d6de16): waitlist POST đã có API-SV08-014, API-SV08-020 Approved cho GET danh sách; màn NoCaregiverAvailablePage hiện gọi POST `/api/v1/bookings/{bookingId}/waitlist` và các endpoint mới chưa có, là việc TV5 cần đồng bộ theo hợp đồng (không sửa code gói khác trong phiên TV4).
- Sửa an toàn trong TV4: các R-37 stub `BookingProfileAccessClientStub` và `BookingOwnershipClientStub` trước trả `true`; nay fail closed (`false`) để profile `stub` không cho xem profile hoặc chọn nhân viên khi booking-service chưa xác nhận.
- Bổ sung sửa TV4 sau khi rà soát: quyền xem public profile được chuyển khỏi controller vào CaregiverProfileServiceImpl; booking-service lỗi trả `503 BOOKING_AUTH_UNAVAILABLE`, từ chối quyền trả 404 để tránh lộ hồ sơ. RestClient của caregiver/dispatch đặt connect timeout 2 giây và read timeout 3 giây. Circuit breaker/retry chưa cấu hình nên R-38 chưa hoàn tất đầy đủ.
- Chạy Spotless: lần đầu phát hiện phần backend TV4 có vi phạm format, đã `spotless:apply` cho caregiver/dispatch (caregiver 185 file, dispatch 62 file được chuẩn hóa), sau đó `spotless:check` PASS. Chạy lại test backend subset sau format: 59 pass (common 32, caregiver 14, dispatch 13); Docker integration tests vẫn bị chặn do không có Docker daemon.
- Sau đó đã bổ sung unit tests cho `CaregiverLevelServiceImpl`, `DispatchDashboardServiceImpl`, `WorkLimitServiceImpl` (3 service mới được test, gồm 4 test case), nên hiện còn 15/20 ServiceImpl chưa có unit test riêng. Kết quả subset cuối sẽ được ghi sau khi chạy lại toàn bộ.
- Xác nhận cuối subset backend: `mvn -pl caregiver-service,dispatch-service -am spotless:check` PASS; test không integration PASS: common 32, caregiver 17, dispatch 16, tổng 65 test, 0 failure/error. Tính trên 20 ServiceImpl ở TV4, 5 đã có unit test; 15 còn thiếu. Testcontainers vẫn chưa chạy được vì không có Docker daemon.

## Kết quả xác minh backend bằng Docker (2026-12-16)

- Docker Desktop daemon `desktop-linux` hoạt động; Testcontainers chạy được PostGIS và Redis.
- `mvn test` từ reactor `backend/` dừng tại `booking-service`: `BookingDemoIntegrationTest.demoProfileSeedsAllBookingStatusesSafely` lỗi do Flyway phát hiện hai migration cùng version `202611240001` (một từ `homecare-common/target/test-classes`, một từ `booking-service/target/classes`). `BookingIntegrationTest` và các unit/security/architecture tests của booking đều pass; reactor modules trước booking gồm common, discovery, config, gateway, identity, customer, caregiver, catalog pass. Các module dispatch trở đi bị skip do reactor dừng.
- Bộ TV4 liên quan (`homecare-common`, `caregiver-service`, `dispatch-service`, có Testcontainers) pass: common 36, caregiver 17, dispatch 16 tests; Spotless check pass.
- Chưa thể đánh dấu TV4 hoàn tất: cần xử lý nguyên nhân migration trùng ở booking-service (chủ TV5), chạy lại reactor đến hết; hoàn tất các story còn thiếu unit tests theo AC, frontend `pnpm lint`/`tsc`/Vitest (lần trước Vitest còn 2 lỗi thuộc TV2 C2) và Playwright; xử lý tương thích API/UI TV5, hậu kiểm bảo mật TV1; chuyển các mục backlog trong file này lên Google Sheet.

## Xác minh tiếp theo sau khi Docker và Chromium sẵn sàng (2026-12-16)

- Frontend hiện tại: ESLint PASS, `tsc -b --noEmit` PASS, Prettier check PASS, Vitest PASS (21 files / 92 tests). Trực tiếp chạy executable trong `node_modules/.bin` vì sandboxed pnpm cố tạo symlink project vào store và trả EPERM.
- Playwright: 23/24 PASS trên cấu hình desktop 1440×900 và phone 390×844. Lỗi duy nhất `C2-E2E-02` phone: document scrollWidth 397px, vượt viewport 390px; thuộc luồng elder mode của C2, không phải TV4. Không sửa vì code đó thuộc gói khác (R-36).
- Backend TV4 có Docker/Testcontainers: common 36, caregiver 17, dispatch 16 tests PASS; Spotless PASS. Full reactor dừng tại `booking-service` do duplicate Flyway version `202611240001` ở TV5; các module sau booking chưa được chạy.
- Chưa có Playwright flow cho TV4. Các feature TV4 chưa được đăng ký vào router `frontend/src/app` do vùng đó thuộc TV1 (R-36); do đó không tự sửa router để thêm test flow.
- Rà lại 20 `ServiceImpl` caregiver/dispatch: mới 5 có lớp unit test tương ứng, 15 thiếu; cần hoàn thiện unit tests cho các lớp còn thiếu trước khi kết luận đủ cổng CI theo AGENTS. Google Sheet vẫn chưa ghi các đề xuất trong mục trên.

## Cập nhật sau khi bổ sung unit test cho toàn bộ ServiceImpl TV4 (2026-12-16)

- Đã thêm 15 test class cho các `ServiceImpl` caregiver/dispatch còn thiếu; hiện có test class tương ứng cho đủ 20/20 `ServiceImpl` trong hai module. Các test mới kiểm tra hành vi lỗi/biên nghiệp vụ (quyền, hồ sơ/đối tác không tồn tại, dữ liệu không hợp lệ, ca quá 12 giờ, không có dữ liệu).
- Kết quả `mvn -pl caregiver-service,dispatch-service -am test`: BUILD SUCCESS; common 36, caregiver 30, dispatch 20 tests; 0 failure/error/skip. Có Docker/Testcontainers cho integration test. Spotless đã áp dụng cho test mới; cần chạy `spotless:check` xác nhận cuối.
- Cập nhật backlog cần ghi vào Google Sheet `15_Change_Log`: đề xuất CL-0053, 2026-12-16, Người sửa `AI`, người/công cụ `Codex (TV4)`, Sheet `Repo (caregiver-service, dispatch-service), 15`, Dòng/ID `15 test class mới cho ServiceImpl; 20/20 ServiceImpl có test class`, Nội dung `Bổ sung unit tests JUnit + Mockito cho 15 ServiceImpl còn thiếu; chạy backend subset có Testcontainers: common 36, caregiver 30, dispatch 20 tests pass`, Lý do `Hoàn thành cổng unit test ServiceImpl theo AGENTS.md`.
- Workbook mở được bằng tài khoản Google đã đăng nhập nhưng phiên điều khiển hiện tại không thao tác được lưới cell để lưu thay đổi; chưa xác nhận dữ liệu lên Sheet. Mục CL-0053 được ghi tại đây theo AGENTS mục 6 để đồng bộ sau.
_(Trống – các mục của TV5 đã được cập nhật trực tiếp lên Google Sheet ngày 2026-12-22, xem CL-0054.)_

> Lưu ý R-36: PR này có bổ sung `@WebMvcTest` 403 và `@Profile("demo")` (tách riêng profile demo, không ảnh hưởng cấu hình mặc định/prod) cho `identity-service` (TV1) và `catalog-service`, `customer-service`, `review-service` (TV2) theo phạm vi enabler `US-15-005` và `US-15-009`. Đề nghị TV1/TV2 hậu kiểm; đồng thời TV4 cần đồng bộ `AffiliationContractResponse` (`API-SV06-037`) trước khi merge C4.
Các mục đặt tên của C3 (TV3) đã được đồng bộ lên Google Sheet ngày 2026-12-22, xem CL-0055.
