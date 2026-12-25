# Thiết kế hệ thống

**Trạng thái: đã được PO duyệt ngày 2026-12-24.** Phần "Đã dựng" mô tả code đang có.

```mermaid
flowchart LR
    V[Người đọc] --> N[Nginx + TLS]
    E[Biên tập viên] --> N
    N --> F[Next.js]
    N --> B[Spring Boot: API + CMS]
    F --> B
    B --> P[(PostgreSQL + PostGIS)]
    B --> R[(Redis)]
    B --> O[Object storage + CDN]
    V --> O
    V --> T[Tile bản đồ]
```

## Đã dựng

- Backend Spring Boot 4.2, Java 21, chạy UTC. Mặc định từ chối mọi endpoint, chỉ mở health check và API công khai (chỉ đọc). Lỗi không trả chi tiết nội bộ.
- Flyway quản lý schema: `V1` bật PostGIS, `V2` tạo bảng nội dung, nguồn, media, duyệt, tài khoản CMS và nhật ký, `V3` bật `unaccent` để tìm không dấu, `V4` thêm `slug_redirect`, `V5` chặn ảnh trùng, `V6` thêm số phiên bản cho ảnh để hai người không ghi đè nhau, `V7` tạo các view `public_*` chỉ chứa nội dung được phép hiện ra. Hibernate chỉ đối chiếu schema.
- CMS tại `/cms` (Thymeleaf): đăng nhập, khóa khi sai nhiều lần, quản lý tài khoản, xem nhật ký. Phiên lưu ở Redis; đổi quyền, khóa hoặc đổi mật khẩu thì phiên cũ hết hiệu lực ở request kế tiếp.
- CMS soạn nội dung: năm loại bài, nguồn, khu vực và làng, tìm và lọc, gửi duyệt và rút lại, xóa và lưu trữ. Mỗi lần lưu ghi một bản vào `content_revision`; bài đang publish thì bảng công khai không đổi cho đến khi bản sửa được duyệt. Markdown bị lọc HTML và ảnh trước khi hiển thị. Xem trước mới chỉ hiện nội dung, chưa theo giao diện trang công khai.
- Ảnh: file nằm trên đĩa ở `MEDIA_DIR` (volume `media-data`), gồm bản gốc, bản hiển thị tối đa 2048 px và ảnh nhỏ. Bản hiển thị được vẽ lại từ điểm ảnh nên không còn tọa độ và thông tin máy ảnh; bản gốc không được phục vụ qua web. Publish bị từ chối khi ảnh hết quyền, thiếu đồng ý hoặc thiếu mô tả. Mỗi lúc chỉ xử lý một ảnh; người chưa đăng nhập gửi file thì bị từ chối trước khi đọc. Trang chính CMS nhắc ảnh sắp hết quyền, ảnh đang công khai mà thiếu đồng ý và bài quá hạn kiểm tra. Trang công khai tự ẩn ảnh hết quyền hoặc thiếu đồng ý (D-20): API không trả ảnh đó nữa và file ảnh trả 404; trình duyệt có thể còn giữ bản cũ tối đa 10 phút.
- CMS duyệt: hàng chờ, so sánh với bản công khai, publish từng bài hoặc theo lô, trả bài, gỡ bài, khôi phục phiên bản. Đường dẫn từng công khai được giữ ở `slug_redirect` (D-19).
- API công khai: đủ các endpoint trong bảng bên dưới. Đọc qua view `public_*` nên không câu truy vấn nào quên lọc. Danh sách đầy đủ theo từng ngôn ngữ nằm trong cache, bộ lọc chạy trên đó; tìm kiếm không cache.
- Làm mới trang công khai (UC-40): publish, gỡ bài, sửa quyền ảnh, nguồn, khu vực hoặc làng thì sau khi lưu xong, backend đổi sang một thế hệ khóa cache mới rồi gọi `POST /api/internal/revalidate` của Next.js, thử tối đa 4 lần. Xóa toàn bộ thay vì từng khóa, vì một bài có mặt ở danh sách, khu vực, lịch trình, bản đồ và sitemap; cách này cũng không để một request đang chạy dở ghi lại dữ liệu cũ.
- Giới hạn tần suất API theo địa chỉ, mỗi phút: 300 lượt đọc, 30 lượt tìm kiếm, 1000 ảnh, đổi được trong `application.yml`. Redis chỉ giữ mã băm của địa chỉ trong một phút. Redis lỗi thì API bỏ qua Redis 10 giây mỗi lần, đọc từ DB và tạm thời không giới hạn.
- Frontend Next.js 16 với một trang tạm, đặt `noindex` đến khi go-live.
- Docker Compose cho dev; CI chạy test backend trên PostGIS và Redis thật.

## Thiết kế

**Module backend** (một ứng dụng, chia theo package): `content`, `media`, `region`, `cms` (tài khoản, quyền, nhật ký), `visitor` (P1).

**API công khai**, chỉ đọc và chỉ trả nội dung `PUBLISHED`:

| Endpoint | Tham số |
|---|---|
| `GET /api/v1/regions`, `/regions/{slug}` | locale |
| `GET /api/v1/places`, `/places/{slug}` | locale, region, category, page |
| `GET /api/v1/itineraries`, `/itineraries/{slug}` | locale, days |
| `GET /api/v1/map/features` | bbox, locale (GeoJSON) |
| `GET /api/v1/services` | locale, region, locality, category, subtype |
| `GET /api/v1/transport-routes` | locale, origin, destination |
| `GET /api/v1/guides`, `/guides/{slug}` | locale, topic |
| `GET /api/v1/search` | locale, q, kind, region |
| `GET /api/v1/sitemap-entries` | |
| `GET /api/v1/photo-credits` | locale (UC-17) |
| `GET /api/v1/photos/{id}`, `/photos/{id}/thumb` | |

`locale` là `en` hoặc `vi`, bắt buộc. Bộ lọc sai bị bỏ qua (UC-01 A4). Địa chỉ cũ trả 301 (D-19). Mỗi mục có giá, giờ hoặc tình trạng đều kèm `checkedAt`; câu lưu ý "thông tin tham khảo, có thể thay đổi" do trang web hiện.

Lỗi trả theo RFC 9457 (`application/problem+json`). Hợp đồng chi tiết sinh từ code bằng springdoc.

**Hai hệ thống đăng nhập.** CMS dùng phiên lưu ở Redis, cookie HttpOnly và CSRF. Khách (P1) dùng JWT ngắn hạn kèm refresh token xoay vòng. Hai chuỗi bảo mật tách riêng nên token khách không vào được CMS.

**Cache.** Backend cache dữ liệu đọc nhiều ở Redis. Khi publish hoặc unpublish, sau khi transaction commit, backend bỏ cache cũ và gọi Next.js làm mới trang qua endpoint nội bộ có secret. Mọi cache có TTL để tự phục hồi nếu một lệnh xóa bị lỗi.

**Deploy.** Một VPS chạy Docker Compose sau Nginx, có staging tách riêng. GitHub Actions build image theo SHA; staging và production là hai environment, production cần PO duyệt. Rollback là chạy lại image trước đó, nên migration phải tương thích ngược.

## Quyết định

- [ADR-0001: Giao diện CMS](adr/0001-cms.md)
- [ADR-0002: Nền bản đồ](adr/0002-map.md)
