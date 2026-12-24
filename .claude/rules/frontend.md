---
paths:
  - "frontend/**"
---

# Quy ước frontend

- Next.js 16 khác các bản trước. Đọc hướng dẫn trong `frontend/node_modules/next/dist/docs/` trước khi dùng API chưa chắc.
- Mặc định dùng Server Component. Chỉ thêm `"use client"` cho phần cần tương tác, ví dụ bản đồ.
- Thiết kế cho màn hình điện thoại trước. Mọi thao tác dùng được bằng bàn phím, ảnh có alt text.
- Chữ trên giao diện có cả tiếng Anh và tiếng Việt, không viết cứng trong component.
- Bản đồ luôn có danh sách thay thế khi tile lỗi hoặc mạng yếu, và có ghi công nhà cung cấp.
- Trang công khai có canonical và hreflang. Giữ `noindex` toàn site đến khi PO duyệt go-live.
- Không tải script analytics trước khi người dùng đồng ý. Không gửi thông tin cá nhân trong event.
- Cài thư viện bằng phiên bản chính xác (`.npmrc` đã đặt sẵn) và commit cả `package-lock.json`.
