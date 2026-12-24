---
paths:
  - "backend/src/main/java/**/*.java"
---

# Kiến trúc backend

## Phân lớp, phụ thuộc một chiều

`Controller → Service → Repository → Database`

- Controller nhận request, gọi một method Service, trả response. Không có logic nghiệp vụ, không gọi Repository.
- Service giữ toàn bộ logic nghiệp vụ và đặt `@Transactional` ở method ghi dữ liệu. Một thao tác nghiệp vụ là một transaction.
- Repository chỉ truy vấn. SQL thô (PostGIS, báo cáo) cũng nằm ở lớp này.
- Controller nhận và trả `record` trong package `dto`, không bao giờ trả Entity: dễ lỗi lazy loading và lộ trường nội bộ như `password_hash`.
- Dùng constructor injection, không đặt `@Autowired` trên field.

## Package theo module

`vn.hagiang.<module>.{controller,service,repository,domain,dto}`, module gồm `content`, `media`, `region`, `cms`, `visitor`. Phần dùng chung nằm ở `vn.hagiang.config` và `vn.hagiang.common`, không phụ thuộc ngược vào module nào.

## Bảo mật và cache

- Mọi endpoint bị từ chối mặc định. Endpoint mới phải được mở tường minh trong `SecurityConfig` và có test cho vai trò sai.
- API công khai chỉ đọc nội dung `PUBLISHED`. Lọc ở câu truy vấn, không lọc sau khi đã tải.
- Đăng nhập CMS và đăng nhập khách là hai `SecurityFilterChain` riêng.
- Publish và unpublish phải xóa cache liên quan sau khi transaction commit.

## SOLID, dùng vừa đủ

- Một Service cho một nhóm nghiệp vụ. Tách khi class có nhiều lý do để thay đổi.
- Chỉ tạo interface khi có từ hai cách cài đặt, hoặc khi cần thay thế dịch vụ ngoài trong test (lưu trữ media, gửi email).
- Ưu tiên code dễ đọc hơn việc tách lớp máy móc.
