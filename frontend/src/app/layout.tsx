import type { Metadata } from "next";
import { Archivo, Be_Vietnam_Pro } from "next/font/google";
import "./globals.css";

// Downloaded at build time and served from our own domain.
const display = Archivo({ subsets: ["latin", "vietnamese"], weight: "700", variable: "--font-display" });
const text = Be_Vietnam_Pro({ subsets: ["latin", "vietnamese"], weight: ["400", "600"], variable: "--font-text" });

export const metadata: Metadata = {
  title: "Hà Giang Atlas",
  description: "Bản đồ và cẩm nang Hà Giang, đang được xây dựng. Map and guide to Hà Giang, under construction.",
  // Keep every environment out of search engines until go-live (gate G9).
  robots: { index: false, follow: false },
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="vi" className={`${display.variable} ${text.variable}`}>
      <body>{children}</body>
    </html>
  );
}
