---
paths:
  - "backend/src/test/**"
  - "frontend/**/*.test.*"
  - "frontend/e2e/**"
---

# Quy ước test

Hướng dẫn đầy đủ: `docs/testing-guide.md`.

- Mỗi tiêu chí nghiệm thu có ít nhất một test, gồm cả trường hợp bị từ chối: thiếu trường, sai vai trò, sai ID, nội dung chưa publish.
- Tên test backend kèm mã use case và luồng: `publish_UC04_A1_rejectsMissingSource`.
- Kiểm tra kết quả thật (dữ liệu, trạng thái, nhật ký), không chỉ kiểm tra "không báo lỗi".
- Test chạm DB dùng Testcontainers qua `TestcontainersConfiguration`. Không dùng H2, không mock DB: H2 không có PostGIS và JSONB.
- E2E chạy trên DB tạo mới cho mỗi lần chạy, không dùng chung DB dev.
- Dữ liệu mẫu có tiền tố `TEST` để không nhầm với dữ liệu thật.
- Không xóa, bỏ qua hay nới test để CI xanh.
