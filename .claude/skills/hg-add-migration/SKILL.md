---
name: hg-add-migration
description: Tạo một Flyway migration mới cho backend Hà Giang đúng quy ước. Chỉ gọi thủ công bằng /hg-add-migration.
disable-model-invocation: true
---

Tạo migration cho: $ARGUMENTS

1. Liệt kê `backend/src/main/resources/db/migration/` và lấy số `V{n}` lớn nhất. Kiểm tra cả các PR đang mở để không trùng số.
2. Đối chiếu bảng, cột trong `docs/ba/data-dictionary-erd.md`. Tài liệu còn `DRAFT` hoặc chưa có bảng đó thì dừng và hỏi PO.
3. Tạo `V{n+1}__mo_ta_ngan.sql`: snake_case, không dấu. Không sửa migration đã merge.
4. Nội dung:
   - Dòng đầu là comment nêu mã yêu cầu và lý do.
   - Khóa chính `uuid`, thời gian `timestamptz`, tọa độ `geography(Point, 4326)`.
   - Ràng buộc đặt ở DB khi có thể: `NOT NULL`, `CHECK`, khóa ngoại, `UNIQUE`. Thêm index cho khóa ngoại và cột hay lọc.
   - Chạy được với phiên bản ứng dụng liền trước, vì rollback là chạy lại image cũ.
   - Không `DROP` hoặc đổi kiểu cột có dữ liệu nếu PO chưa đồng ý.
5. Thêm hoặc sửa Entity tương ứng, rồi chạy `/hg-verify`. Hibernate ở chế độ `validate` sẽ báo nếu Entity lệch schema.
