# Frontend Feature Template (`src/features/_template`, `R-33`)

Khi tạo mới một feature trong `frontend/src/features/<feature-kebab>/`, giữ đúng cấu trúc chuẩn dưới đây (tham khảo triển khai thực tế tại `frontend/src/features/care-recipient/` và `docs/GOLDEN_SAMPLE.md`):

```
frontend/src/features/<feature-kebab>/
├── api/
│   └── use<Feature>.ts          # TanStack Query hooks gọi apiClient (openapi-fetch), đăng ký tên trong 11_Naming_Registry
├── components/
│   └── <ComponentName>.tsx      # Component nội bộ của feature (chỉ dùng src/shared/ui và token --hc-*)
├── pages/
│   ├── <PageName>Page.tsx       # Bắt buộc comment // WF-X-YY ở đầu file và đăng ký <PageName>Page trong 11_Naming_Registry
│   └── <PageName>Page.test.tsx  # Vitest + React Testing Library + MSW giả lập API (R-20, R-37)
├── store/                       # Zustand UI store nhỏ (nếu cần, không giữ server state hay token)
└── types/                       # Kiểu dẫn xuất từ components['schemas'] trong @/shared/api/schema
```

Quy tắc bắt buộc (`R-21`, `R-32`):

1. Không dùng `#hex` / `rgb()`, `style={{...}}`, hoặc class Tailwind tùy ý `[...]` bên ngoài `src/shared/theme`.
2. Mọi chuỗi giao diện đặt trong `src/i18n/vi.json`; tiền tệ và ngày giờ định dạng qua `AppFormatters`.
3. Không bao giờ gọi `fetch` trực tiếp trong component hoặc lưu token / dữ liệu sức khỏe vào `localStorage` / `sessionStorage` / `IndexedDB`.
