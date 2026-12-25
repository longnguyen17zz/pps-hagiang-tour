// @vitest-environment node
import { revalidateTag } from "next/cache";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { POST } from "./route";

vi.mock("next/cache", () => ({ revalidateTag: vi.fn() }));

const call = (secret?: string) =>
  POST(new Request("http://localhost/api/internal/revalidate", { method: "POST", headers: secret ? { "X-Internal-Secret": secret } : {} }));

beforeEach(() => vi.stubEnv("INTERNAL_API_SECRET", "TEST-secret"));

afterEach(() => {
  vi.unstubAllEnvs();
  vi.mocked(revalidateTag).mockClear();
});

test("UC-40: the backend drops all cached content at once", async () => {
  expect((await call("TEST-secret")).status).toBe(204);
  expect(revalidateTag).toHaveBeenCalledExactlyOnceWith("public-content", { expire: 0 });
});

test.each([undefined, "wrong", "TEST-secret2"])("a call with secret %s is refused", async (secret) => {
  expect((await call(secret)).status).toBe(404);
  expect(revalidateTag).not.toHaveBeenCalled();
});

test("without a configured secret nobody gets in", async () => {
  vi.stubEnv("INTERNAL_API_SECRET", "");
  expect((await call("")).status).toBe(404);
  expect((await call("anything")).status).toBe(404);
  expect(revalidateTag).not.toHaveBeenCalled();
});
