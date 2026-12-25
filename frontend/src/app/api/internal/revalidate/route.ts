import { createHash, timingSafeEqual } from "node:crypto";
import { revalidateTag } from "next/cache";
import { PUBLIC_CONTENT_TAG } from "@/lib/public-content";

const digest = (text: string) => createHash("sha256").update(text).digest();

/** UC-40 step 2: the backend calls this after a change is saved. Removed content must be gone at once, so nothing stale is served. */
export async function POST(request: Request) {
  const secret = process.env.INTERNAL_API_SECRET;
  const sent = request.headers.get("x-internal-secret");
  if (!secret || !sent || !timingSafeEqual(digest(sent), digest(secret))) {
    return new Response(null, { status: 404 });
  }
  revalidateTag(PUBLIC_CONTENT_TAG, { expire: 0 });
  return new Response(null, { status: 204 });
}
