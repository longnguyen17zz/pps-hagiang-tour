import { readdirSync, readFileSync } from "node:fs";
import path from "node:path";
import { expect, test } from "vitest";

// Phase 1 is information only. Disclaimers that say "we do not take bookings"
// are legitimate: list such a file in ALLOWED after review.
const ALLOWED: string[] = [];
const FORBIDDEN =
  /book(ing)?[\s_-]?now|reserve now|checkout|payment|deposit|đặt (chỗ|phòng|tour|xe|ngay|cọc)|giữ chỗ|thanh toán/i;

test("no booking or payment wording in the UI source", () => {
  const src = path.resolve(import.meta.dirname);
  const offenders = readdirSync(src, { recursive: true, encoding: "utf8" })
    .map((file) => file.replaceAll("\\", "/"))
    .filter((file) => /\.(tsx?|json)$/.test(file) && !/\.test\.tsx?$/.test(file))
    .filter((file) => !ALLOWED.includes(file))
    .filter((file) => FORBIDDEN.test(readFileSync(path.join(src, file), "utf8").normalize("NFC")));
  expect(offenders).toEqual([]);
});
