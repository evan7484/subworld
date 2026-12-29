import { createHmac } from "node:crypto";
import { headers } from "next/headers";

/** 보낸 사람의 주소를 알아볼 수 없는 값으로 바꾼다. 짧은 시간의 횟수를 셀 때만 쓴다. */
export async function clientKey(): Promise<string> {
  const h = await headers();
  const ip = h.get("x-real-ip") ?? h.get("x-forwarded-for")?.split(",")[0].trim() ?? "local";
  return createHmac("sha256", process.env.INTERNAL_API_TOKEN ?? "").update(ip).digest("base64url").slice(0, 22);
}
