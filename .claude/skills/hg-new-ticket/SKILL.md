---
name: hg-new-ticket
description: Làm trọn một ticket của dự án Hà Giang theo quy trình chuẩn, từ tiêu chí nghiệm thu đến PR. Chỉ gọi thủ công bằng /hg-new-ticket.
disable-model-invocation: true
---

Ticket: $ARGUMENTS

1. **Đọc**: tìm ticket trong `docs/ba/roadmap.md` và yêu cầu liên quan trong `docs/SRS.md`. Phụ thuộc chưa xong hoặc tài liệu còn `DRAFT` thì dừng và báo.
2. **Tiêu chí nghiệm thu**: viết trước khi code, gồm cả trường hợp bị từ chối. Có điểm chưa rõ thì hỏi PO.
3. **Nhánh**: tạo từ `main` mới nhất, tên `feat/hg-xx-mo-ta`.
4. **Code theo lát dọc**: DB, service, API, UI cần cho ticket này và không làm thêm việc khác. Phạm vi thay đổi thì dừng và hỏi.
5. **Test** theo `.claude/rules/testing.md`, rồi chạy `/hg-verify`.
6. **Tự review** diff: phạm vi, phân quyền, dữ liệu chưa publish, thông tin cá nhân, secret.
7. **PR**: nêu mã ticket, tiêu chí nghiệm thu, bằng chứng kiểm tra, phần chưa làm. Cập nhật `docs/production-checklist.md` nếu có bằng chứng mới. Không tự merge, không tự deploy.
