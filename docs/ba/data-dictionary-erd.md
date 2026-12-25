# ERD và từ điển dữ liệu

**Trạng thái: ERD đã được PO duyệt ngày 2026-12-24 (D-15).** Phần mẫu CSV ở cuối vẫn là DRAFT, chờ Phòng Data ([BQ-03](decisions.md)).

## Trang nào lấy dữ liệu từ đâu

| Phần hiển thị | Lấy từ |
|---|---|
| Trang khu vực: trả lời nhanh, nổi bật, đi lại, xăng xe, thời tiết, món ăn, lưu ý | `region`, `translation`, `content_section` |
| Địa điểm trong khu vực: loại, thời gian tham quan, mẹo, bản đồ | `place`, `content_section` |
| Danh sách chỗ ở, quán ăn cạnh bản đồ, lọc theo làng và loại | `service_listing`, `locality` |
| Số chỗ ở, quán ăn, khoảng cách tới điểm gần đó | Tính từ dữ liệu đã publish và tọa độ, không nhập tay |
| Lịch trình từng ngày: giờ, điểm dừng, bữa ăn, nghỉ đêm, km | `itinerary_day`, `itinerary_stop` |
| Xe khách: tuyến, loại xe, thời gian đi, giá, giờ chạy | `transport_route` |
| Thuê xe máy, giấy phép biên giới, Tết, mùa hoa | `service_listing`, `guide` |
| Bảng 12 tháng | `month_note` |
| Hỏi đáp | `faq_item` |
| Trang ghi nguồn ảnh | `media_asset` |

Không có chỗ lưu cho: giá tour, điểm đánh giá lấy từ nền tảng khác, số chỗ còn trống.

## ERD

```mermaid
erDiagram
    region ||--o{ place : contains
    region ||--o{ service_listing : contains
    region ||--o{ locality : contains
    locality ||--o{ place : groups
    locality ||--o{ service_listing : groups
    content_item ||--o| region : introduces
    source ||--o{ content_source : cites
    content_item ||--o{ content_source : has
    content_item ||--o{ translation : has
    content_item ||--o{ slug_redirect : moved_from
    content_item ||--o| place : is
    content_item ||--o| itinerary : is
    content_item ||--o| service_listing : is
    content_item ||--o| guide : is
    content_item ||--o{ content_section : has
    content_item ||--o{ faq_item : has
    content_item ||--o{ media_usage : uses
    media_asset ||--o{ media_usage : used_in
    itinerary ||--o{ itinerary_day : has
    itinerary_day ||--o{ itinerary_stop : has
    region ||--o{ itinerary_day : overnight_in
    service_listing ||--o{ transport_route : runs
    guide ||--o{ month_note : has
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
- Tọa độ dùng WGS84 (SRID 4326), kiểu `geography` nên khoảng cách tính bằng mét.
- Bảng con của từng loại nội dung và `translation` có thêm cột kỹ thuật `kind`, để khóa ngoại bảo đảm dòng đó gắn đúng loại nội dung.
- Bảng tài khoản khách (P1) được tạo ở HG-15.
- Giá là số nguyên VND, chỉ để tham khảo, hiển thị kèm ngày kiểm tra của nội dung.
- Mọi chữ hiển thị đều có bản tiếng Việt và tiếng Anh: đoạn văn nằm ở `translation` và `content_section`, ghi chú ngắn dùng cặp cột `_vi`, `_en`.

## content_item: phần chung của mọi nội dung

| Trường | Kiểu | Bắt buộc | Ghi chú |
|---|---|---|---|
| id | uuid | ✓ | |
| kind | enum | ✓ | REGION, PLACE, ITINERARY, SERVICE, GUIDE |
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

## content_section và faq_item

| Bảng | Trường | Ghi chú |
|---|---|---|
| content_section | content_id, locale, section_key, position, heading, body | Duy nhất theo bốn trường đầu. Một `section_key` có thể có nhiều mục, ví dụ mỗi món ăn một mục |
| faq_item | content_id, locale, position, question, answer | |

`section_key`: HIGHLIGHT, TIP, OPENING, FEE, PRICE, REQUIREMENT, GETTING_THERE, GETTING_AROUND, FUEL, WEATHER, FOOD, STAY_ADVICE, NOTICE. Phần "trả lời nhanh" dùng `translation.summary`.

## Các bảng theo loại nội dung

| Bảng | Trường chính |
|---|---|
| region | code, name_vi, name_en, sort_order, location (Point), content_id (bài giới thiệu, có thể trống). Dữ liệu ban đầu: HA_GIANG_CITY, QUAN_BA, YEN_MINH, LUNG_CU, DONG_VAN, MEO_VAC, DU_GIA |
| locality | region_id, code, name_vi, name_en, location (Point), loop_km. Làng hoặc khu trong khu vực, ví dụ Lô Lô Chải thuộc Lũng Cú |
| place | category (VIEWPOINT, VILLAGE, MARKET, PASS, CAVE, HERITAGE, OTHER), region_id, locality_id (có thể trống), location (Point), address_current, visit_minutes_min, visit_minutes_max |
| itinerary | days, difficulty, distance_km, path (LineString, có thể trống) |
| itinerary_day | itinerary_id, day_no, title_vi, title_en, summary_vi, summary_en, distance_km, travel_minutes, meals (BREAKFAST, LUNCH, DINNER), overnight_region_id (trống ở ngày cuối) |
| itinerary_stop | day_id, position, place_id (trống nếu là chặng nghỉ, ăn), suggested_time, note_vi, note_en, leg_distance_km, leg_minutes |
| service_listing | category (STAY, VEHICLE_RENTAL, FOOD, TRANSPORT, TOUR_OPERATOR, OTHER), subtype, region_id, locality_id (có thể trống), location (Point), name, address, phone, website, rents_motorbike, price_min, price_max, price_unit (PER_NIGHT, PER_DAY, PER_PERSON), operating_status |
| transport_route | service_id, origin_vi, origin_en, destination_vi, destination_en, vehicle_type, duration_min, duration_max (phút), price_min, price_max, departure_times (time[]), pickup_note_vi, pickup_note_en. Mỗi chiều một dòng |
| guide | topic (SEASON, PERMIT, LICENSE, SAFETY, TRANSPORT, HOLIDAY, CULTURE, OTHER) |
| month_note | content_id (bài cẩm nang), month (1–12), temp_min, temp_max, weather_vi, weather_en, highlight_vi, highlight_en, crowd_level (LOW, MEDIUM, HIGH) |

`subtype` theo loại: STAY có HOMESTAY, HOTEL, HOSTEL, RESORT; FOOD có RESTAURANT, CAFE; VEHICLE_RENTAL có SEMI_AUTO, MANUAL, EASY_RIDER. Loại khác để trống. Khu vực của nhà xe là nơi đặt văn phòng ở Hà Giang.

`departure_times` là lịch chạy tham khảo tại ngày kiểm tra, không phải chuyến còn chỗ.

`operating_status` nhận `UNKNOWN` (mặc định), `REPORTED_OPEN`, `REPORTED_CLOSED`. Đây là tình trạng hoạt động tại ngày kiểm tra, không phải tình trạng còn chỗ.

## View cho trang công khai

`public_item`, `public_region`, `public_locality`, `public_photo` (V7) chỉ chứa bài `PUBLISHED`, bản dịch `is_ready` và ảnh còn quyền, đủ đồng ý. API công khai chỉ đọc nội dung qua các view này. Đổi hoặc xóa cột mà view dùng thì phải tạo lại view trong cùng migration.

## source và media_asset

| Bảng | Trường | Ghi chú |
|---|---|---|
| source | type (FIELD, OFFICIAL, INTERVIEW, WEB), title, url, collected_by, collected_at, rights_note | Nguồn của nội dung |
| media_asset | storage_key, mime, width, height, checksum, version | Tệp gốc |
| media_asset | author, license, source_url, license_expires_at | Bắt buộc có author và license |
| media_asset | shows_people, consent_status (NOT_NEEDED, OBTAINED, MISSING), consent_ref | `consent_ref` là mã hồ sơ, không lưu giấy tờ cá nhân trong DB |
| media_usage | content_id, media_id, position, alt_vi, alt_en, caption_vi, caption_en, is_illustrative | Alt text bắt buộc khi publish. `is_illustrative` thì hiển thị nhãn "ảnh minh họa" |

## Quản trị và tài khoản

| Bảng | Trường chính |
|---|---|
| slug_redirect | locale, kind, old_slug, content_id. Đường dẫn cũ trỏ tới nội dung (D-19) |
| cms_user | email, password_hash, roles, is_active, last_login_at |
| audit_log | actor_id, action, entity, entity_id, before, after, created_at. Ứng dụng chỉ có quyền thêm |
| content_revision | content_id, version, snapshot (jsonb), created_by, created_at |
| visitor (P1) | email, password_hash, email_verified_at, display_name, locale, is_active (D-22) |
| saved_trip (P1) | visitor_id, title, stops (jsonb) |
| share_link (P1) | trip_id, token_hash, expires_at, revoked_at |

Phiên CMS, refresh token và bộ đếm rate limit nằm trong Redis.

## Mẫu bàn giao từ Phòng Data

Đề xuất CSV UTF-8, một file cho mỗi loại, tên cột trùng tên trường ở trên. Đoạn văn theo khóa thì thêm đuôi ngôn ngữ, ví dụ `tip_vi`, `tip_en`. Ngày, điểm dừng, tuyến xe, bảng tháng và hỏi đáp là file riêng, nối với nội dung chính bằng mã. Nội dung nhập vào luôn ở trạng thái `DRAFT`. Dòng thiếu tên, khu vực, nguồn hoặc tọa độ không hợp lệ bị từ chối kèm số dòng và lý do.
