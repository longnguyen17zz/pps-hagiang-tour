---
name: hg-cross-review
description: Cho các agent chấm chéo một ticket hoặc PR của dự án Hà Giang trước khi xin PO merge. Dùng sau khi test đã xanh, hoặc khi được yêu cầu kiểm tra chéo.
---

1. Xác định nhánh, PR và các `UC-*` của ticket.
2. Chạy song song, mỗi agent một lượt, không cho agent này xem kết quả của agent kia:
   - `code-reviewer`: đúng sai, phân quyền, phạm vi của phần thay đổi.
   - `qa-reviewer`: use case so với code và test.
   - `security-auditor`: chỉ khi đổi đăng nhập, phân quyền, tải file, API công khai hoặc cấu hình triển khai.
3. Không sửa file trong lúc agent đang đọc.
4. Tự kiểm chứng từng phát hiện bằng code hoặc test. Agent có thể sai. Lỗi thật thì viết test tái hiện rồi sửa.
5. Chạy lại toàn bộ kiểm tra bằng `/hg-verify`.
6. Ghi vào PR: đã sửa gì, để lại gì và vì sao, câu hỏi nào cần PO trả lời. Không tự merge.
