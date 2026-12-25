# Kiến trúc thông tin và sitemap

**Trạng thái: đã được PO duyệt ngày 2026-12-25 ([D-31](decisions.md)).**

## Sitemap

| Màn hình | Tiếng Anh | Tiếng Việt |
|---|---|---|
| Trang chủ | `/en` | `/vi` |
| Tìm kiếm | `/en/search` | `/vi/tim-kiem` |
| Khu vực | `/en/regions/{slug}` | `/vi/khu-vuc/{slug}` |
| Danh sách địa điểm | `/en/places` | `/vi/dia-diem` |
| Chi tiết địa điểm | `/en/places/{slug}` | `/vi/dia-diem/{slug}` |
| Danh sách lịch trình | `/en/itineraries` | `/vi/lich-trinh` |
| Chi tiết lịch trình | `/en/itineraries/{slug}` | `/vi/lich-trinh/{slug}` |
| Bản đồ | `/en/map` | `/vi/ban-do` |
| Dịch vụ tham khảo | `/en/services` | `/vi/dich-vu` |
| Xe khách đến Hà Giang | `/en/transport` | `/vi/xe-khach` |
| Cẩm nang | `/en/guides`, `/en/guides/{slug}` | `/vi/cam-nang`, `/vi/cam-nang/{slug}` |
| Giới thiệu, nguồn dữ liệu, quyền riêng tư, liên hệ | `/en/about`, ... | `/vi/gioi-thieu`, ... |
| Nguồn ảnh | `/en/photo-credits` | `/vi/nguon-anh` |
| Tự lập lộ trình | `/en/plan` | `/vi/lap-lo-trinh` |
| P1: lộ trình của tôi, liên kết chia sẻ | `/en/my-trips`, `/en/s/{token}` | `/vi/lo-trinh-cua-toi`, `/vi/s/{token}` |

Menu chính: Địa điểm, Lịch trình, Bản đồ, Cẩm nang, Dịch vụ.

## Quy tắc URL

- `/` chuyển đến `/en` hoặc `/vi` theo ngôn ngữ trình duyệt, mặc định `/en`.
- Đổi slug thì tạo chuyển hướng 301 từ slug cũ.
- URL có bộ lọc trỏ canonical về trang danh sách gốc. CMS, tìm kiếm, tự lập lộ trình, `/my-trips` và `/s/` đặt `noindex`.
- Mỗi từ khóa chính ứng với một URL duy nhất.

## Tên gọi hành chính

Từ 01/07/2025, tỉnh Hà Giang đã sáp nhập vào tỉnh Tuyên Quang và cấp huyện không còn. Du khách vẫn tìm "Ha Giang", "Đồng Văn", "Mèo Vạc". Website điều hướng theo **khu vực du lịch** và lưu địa chỉ hành chính hiện hành ở một trường riêng.

Bảy khu vực, theo thứ tự đường đi ([D-11](decisions.md)): TP Hà Giang, Quản Bạ, Yên Minh, Lũng Cú, Đồng Văn, Mèo Vạc, Du Già.
