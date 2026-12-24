# Công cụ đã dùng

Ghi lại mọi GitHub Action, MCP, hook, plugin agent trước khi đưa vào dự án. Thư viện ứng dụng nằm trong `package-lock.json` và `pom.xml`.

| Công cụ | Phiên bản | SHA | Vai trò | Quyền |
|---|---|---|---|---|
| actions/checkout | v7.0.1 | `3d3c42e5aac5ba805825da76410c181273ba90b1` | Lấy mã nguồn trong CI | `contents: read` |
| actions/setup-node | v7.2.0 | `8fccf151e3ba8038c300f83b40c8fd1e94f9c5ce` | Cài Node, cache npm | `contents: read` |
| actions/setup-java | v6.3.0 | `d1374f8ac74474200d16ef8ecee22c7ae7a51880` | Cài JDK, cache Maven | `contents: read` |

Dự án chưa cài MCP, hook hay plugin agent nào trong repo.
