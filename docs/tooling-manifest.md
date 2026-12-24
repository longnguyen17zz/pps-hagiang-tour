# Công cụ đã dùng

Ghi lại mọi GitHub Action, MCP, hook, plugin agent trước khi đưa vào dự án. Thư viện ứng dụng nằm trong `package-lock.json` và `pom.xml`.

| Công cụ | Phiên bản | SHA | Vai trò | Quyền |
|---|---|---|---|---|
| actions/checkout | v7.0.1 | `3d3c42e5aac5ba805825da76410c181273ba90b1` | Lấy mã nguồn trong CI | `contents: read` |
| actions/setup-node | v7.2.0 | `8fccf151e3ba8038c300f83b40c8fd1e94f9c5ce` | Cài Node, cache npm | `contents: read` |
| actions/setup-java | v6.3.0 | `d1374f8ac74474200d16ef8ecee22c7ae7a51880` | Cài JDK, cache Maven | `contents: read` |

## Cấu hình Claude Code (`.claude/`)

| Phần | Nội dung |
|---|---|
| `rules/` | Quy tắc backend, frontend, test và phạm vi, nạp theo file đang sửa |
| `skills/` | `/hg-new-ticket`, `/hg-add-migration`, `/hg-verify`; tự viết, chỉ có hướng dẫn, không kèm script |
| `settings.json` | Quyền chạy lệnh dùng chung: cho phép kiểm tra, hỏi trước khi merge, chặn đọc `.env` và force push |
| `launch.json` | Cách chạy frontend và backend để xem trước |

Repo chưa có MCP, hook hay plugin nào.
