---
paths:
  - "backend/src/main/**"
  - "frontend/src/**"
---

# Bám đúng tài liệu và phạm vi

`docs/` là nguồn chuẩn. Code khác tài liệu là lỗi, kể cả khi code trông hợp lý.

## Trước khi viết logic nghiệp vụ

1. Tìm mã yêu cầu (`FR-*`, `NFR-*`) trong `docs/SRS.md`, use case trong `docs/ba/use-cases.md`, và xem `docs/ba/decisions.md` có câu hỏi `BQ-xx` nào còn chặn không.
2. Đối chiếu bảng, cột, enum trong `docs/ba/data-dictionary-erd.md`. Dùng đúng tên và kiểu.
3. Xem trạng thái ở đầu file. Tài liệu còn `DRAFT` thì hỏi PO, chưa code theo.
4. Ghi mã yêu cầu trong Javadoc của method Service, ví dụ `/** FR-CMS-02, UC-04: publish nội dung. */`

## Khi thiếu hoặc mâu thuẫn thông tin

Dừng lại và hỏi, nêu rõ đang thiếu gì. Không tự chọn giá trị "nghe hợp lý", không tự thêm trạng thái, cột hay bước duyệt. Khi PO chốt quy tắc mới, ghi thành `D-xx` trong `docs/ba/decisions.md` và cập nhật tài liệu liên quan trong cùng PR.

## Luôn đúng ở giai đoạn 1

- Không có đặt chỗ, thanh toán, đặt cọc, giữ chỗ hay tình trạng còn chỗ. Không sửa `NoBookingScopeTests` hoặc `no-booking-scope.test.ts` để cho qua.
- Giá, giờ mở cửa và tình trạng dịch vụ hiển thị kèm ngày kiểm tra và lưu ý tham khảo.
- Không bịa địa điểm, giá, khoảng cách, đánh giá hay ảnh. Thiếu dữ liệu thì để `UNKNOWN` hoặc `DRAFT`.
- Ảnh phải có tác giả, giấy phép, tình trạng đồng ý và alt text thì mới được publish.
