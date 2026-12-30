import { createHash, timingSafeEqual } from "node:crypto";
import type { NextRequest } from "next/server";

const hash = (text: string) => createHash("sha256").update(text).digest();

/** Vercel Cron이 부른 것인지. CRON_SECRET을 아는 쪽만 부를 수 있다. */
export function isCron(request: NextRequest): boolean {
  const secret = process.env.CRON_SECRET;
  const given = request.headers.get("authorization") ?? "";
  return Boolean(secret) && timingSafeEqual(hash(given), hash(`Bearer ${secret}`));
}
