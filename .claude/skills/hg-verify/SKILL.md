---
name: hg-verify
description: Chạy toàn bộ kiểm tra giống CI cho dự án Hà Giang (lint, typecheck, test, build, integration test). Dùng trước khi commit, mở PR, hoặc khi cần xác nhận code chạy đúng.
---

1. Kiểm tra Docker đang chạy bằng `docker info`. Backend test cần Docker. Nếu chưa chạy thì báo người dùng mở Docker Desktop.
2. Chạy song song hai phần, chỉ bỏ phần không có thay đổi:

   ```bash
   cd frontend && npm run lint && npm run typecheck && npm test && npm run build
   cd backend && ./mvnw -B verify
   ```

3. Nếu `package.json` thay đổi, chạy `npm ci` để chắc chắn lockfile khớp. CI sẽ fail nếu lockfile lệch.
4. Báo kết quả từng phần kèm số test đã chạy. Có lỗi thì trích đúng dòng lỗi. Phần nào chưa chạy thì nói rõ là chưa chạy.

Lỗi `invalid value for parameter "TimeZone": "Asia/Saigon"` nghĩa là JVM chưa chạy UTC. Khi chạy test từ IDE, thêm `-Duser.timezone=UTC`.
