import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Hà Giang – thông tin du lịch",
  description: "Website thông tin du lịch Hà Giang, đang được xây dựng.",
  // Keep every environment out of search engines until go-live (gate G9).
  robots: { index: false, follow: false },
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="vi">
      <body>{children}</body>
    </html>
  );
}
