# ERD và từ điển dữ liệu

**Trạng thái: DRAFT, chờ PO và Phòng Data duyệt.** Migration `V2` chỉ được viết sau khi tài liệu này được duyệt.

## ERD

```mermaid
erDiagram
    region ||--o{ place : contains
    region ||--o{ service_listing : contains
    source ||--o{ content_source : cites
    content_item ||--o{ content_source : has
    content_item ||--o{ translation : has
    content_item ||--o| place : is
    content_item ||--o| itinerary : is
    content_item ||--o| service_listing : is
    content_item ||--o| guide : is
    content_item ||--o{ media_usage : uses
    media_asset ||--o{ media_usage : used_in
    itinerary ||--o{ itinerary_stop : has
    place ||--o{ itinerary_stop : visited_at
    content_item ||--o{ approval_flow : reviewed_in
    cms_user ||--o{ approval_flow : submits_or_decides
    cms_user ||--o{ audit_log : writes
    visitor ||--o{ saved_trip : owns
    saved_trip ||--o{ share_link : shared_by
```

## Quy ước

- Khóa chính là UUID và không đổi, để hệ thống ở giai đoạn sau dùng chung ID.
- Thời gian lưu UTC (`timestamptz`), hiển thị theo giờ Việt Nam.
- Tọa độ dùng WGS84 (SRID 4326).

## content_item: phần chung của mọi nội dung

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| id | uuid | ✓ | |
| kind | enum | ✓ | PLACE, ITINERARY, SERVICE, GUIDE |
| status | enum | ✓ | DRAFT, IN_REVIEW, PUBLISHED, ARCHIVED |
| checked_at | date | khi publish | Ngày kiểm tra thông tin ngoài thực tế |
| check_due_at | date | | Hạn kiểm tra lại, để trống được, chỉ dùng để nhắc |
| created_by, reviewed_by | uuid | reviewed_by khi publish | Có thể là cùng một người (D-10) |
| reviewed_at, published_at | timestamptz | khi publish | |
| version | int | ✓ | Chống ghi đè khi hai người cùng sửa |

Ràng buộc ở DB: `PUBLISHED` thì phải có `checked_at`, `reviewed_by` và `reviewed_at`. Dịch vụ kiểm tra thêm phải có ít nhất một nguồn và mọi ảnh còn quyền sử dụng.

## approval_flow: mỗi lần gửi duyệt là một dòng

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| id, content_id | uuid | ✓ | |
| status | enum | ✓ | PENDING, APPROVED, REJECTED, CANCELLED. Mỗi nội dung có tối đa một dòng PENDING |
| submitted_by, submitted_at | uuid, timestamptz | ✓ | |
| approver_id, decided_at | uuid, timestamptz | khi quyết định | |
| comment | text | khi từ chối | Lý do |
| batch_id | uuid | | Nhóm các bài duyệt cùng lô |

## translation

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| content_id, locale | uuid, enum | ✓ | `en`, `vi`; duy nhất theo cặp |
| slug | text | ✓ | Duy nhất theo locale và kind |
| title, summary, body | text | title | body là Markdown, không nhận HTML thô |
| seo_title, seo_description | text | | |
| is_ready | bool | ✓ | Bản dịch chưa sẵn sàng thì không hiển thị |

## Các bảng theo loại nội dung

| Bảng | Trường chính |
|---|---|
| region | code, name_vi, name_en, sort_order. Dữ liệu ban đầu: HA_GIANG_CITY, QUAN_BA, YEN_MINH, LUNG_CU, DONG_VAN, MEO_VAC, DU_GIA |
| place | category (VIEWPOINT, VILLAGE, MARKET, PASS, CAVE, HERITAGE, OTHER), region_id, location (Point), address_current, opening_note, fee_note |
| itinerary | days, difficulty, distance_km, vehicle_note, path (LineString, có thể trống) |
| itinerary_stop | itinerary_id, day_no, position, place_id, note, leg_distance_km, leg_minutes |
| service_listing | category (STAY, VEHICLE_RENTAL, FOOD, TRANSPORT, TOUR_OPERATOR, OTHER), region_id, name, phone, website, price_min, price_max, price_note, operating_status |
| guide | topic |

`operating_status` nhận `UNKNOWN` (mặc định), `REPORTED_OPEN`, `REPORTED_CLOSED`. Đây là tình trạng hoạt động tại ngày kiểm tra, không phải tình trạng còn chỗ.

## source và media_asset

| Bảng | Trường | Ghi chú |
|---|---|---|
| source | type (FIELD, OFFICIAL, INTERVIEW, WEB), title, url, collected_by, collected_at, rights_note | Nguồn của nội dung |
| media_asset | storage_key, mime, width, height, checksum | Tệp gốc |
| media_asset | author, license, source_url, license_expires_at | Bắt buộc có author và license |
| media_asset | shows_people, consent_status (NOT_NEEDED, OBTAINED, MISSING), consent_ref | `consent_ref` là mã hồ sơ, không lưu giấy tờ cá nhân trong DB |
| media_usage | content_id, media_id, position, alt_vi, alt_en | Alt text bắt buộc khi publish |

## Quản trị và tài khoản

| Bảng | Trường chính |
|---|---|
| cms_user | email, password_hash, roles, is_active, last_login_at |
| audit_log | actor_id, action, entity, entity_id, before, after, created_at. Ứng dụng chỉ có quyền thêm |
| content_revision | content_id, version, snapshot (jsonb), created_by, created_at |
| visitor (P1) | email, password_hash, email_verified_at |
| saved_trip (P1) | visitor_id, title, stops (jsonb) |
| share_link (P1) | trip_id, token_hash, expires_at, revoked_at |

Phiên CMS, refresh token và bộ đếm rate limit nằm trong Redis.

## Mẫu bàn giao từ Phòng Data

Đề xuất CSV UTF-8, một file cho mỗi loại, tên cột trùng tên trường ở trên. Nội dung nhập vào luôn ở trạng thái `DRAFT`. Dòng thiếu tên, khu vực, nguồn hoặc tọa độ không hợp lệ bị từ chối kèm số dòng và lý do.
