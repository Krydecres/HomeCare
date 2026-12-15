# Backend Service Template (`_template-service`, `R-33`)

Khi tạo mới một microservice (chỉ khi đã được khai báo trong `09_Service_Catalog`), sao chép cấu trúc chuẩn dưới đây (tham khảo code hoàn chỉnh tại `backend/customer-service` và `docs/GOLDEN_SAMPLE.md`):

```
backend/<service>-service/
├── pom.xml                                        # Kế thừa vn.homecare:homecare-backend
└── src/
    ├── main/
    │   ├── java/vn/homecare/<pkg>/
    │   │   ├── <PascalName>ServiceApplication.java
    │   │   ├── client/                            # @HttpExchange + Stub* (@Profile("stub") theo R-37)
    │   │   ├── config/                            # RestClient LoadBalancerInterceptor + RabbitMQ Declarables
    │   │   ├── controller/                        # @RestController + @Valid + @PreAuthorize (không gọi Repository/Entity)
    │   │   ├── dto/request/                       # Java record + Bean Validation
    │   │   ├── dto/response/                      # Java record (ẩn/che PII qua PiiMasker)
    │   │   ├── entity/                            # JPA Entity + @Convert(converter = EncryptedStringConverter.class)
    │   │   ├── event/                             # Outbox event record + @RabbitListener (IdempotentConsumer)
    │   │   ├── exception/                         # Ném BusinessException(HttpStatus, errorCode, message)
    │   │   ├── mapper/                            # @Mapper(componentModel = "spring")
    │   │   ├── repository/                        # Spring Data JPA Repository
    │   │   ├── scheduler/                         # @Scheduled jobs (nếu có)
    │   │   ├── security/                          # Tiện ích đọc accountId/roles từ Jwt
    │   │   └── service/                           # Interface XxxService; triển khai ở service/impl/XxxServiceImpl (@Transactional)
    │   └── resources/
    │       ├── application.yml                    # ddl-auto: validate, default_schema: <schema>, secret từ biến môi trường
    │       └── db/migration/
    │           ├── V202611240001__create_outbox_and_processed_events.sql
    │           └── V<yyyyMMddHHmm>__create_<pkg>_tables.sql
    └── test/java/vn/homecare/<pkg>/
        ├── ArchitectureTest.java                  # ArchTests.in(HomecareArchitectureRules.class)
        ├── controller/<PascalName>SecurityTest.java # @WebMvcTest kiểm tra 401 & 403 theo 13_RBAC
        ├── service/impl/*ServiceImplTest.java     # Unit test JUnit 5 + Mockito
        └── it/<PascalName>IntegrationTest.java    # @Testcontainers PostgreSQL/PostGIS thực tế
```

> Lưu ý `check-naming.py`: mọi `class` / `interface` / `enum` / `record` trong `backend/**/src/main/java/**/*.java` phải được đăng ký trong `docs/backlog/11_Naming_Registry.csv` trước khi mở PR (`R-10`).
