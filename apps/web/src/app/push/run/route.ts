import { createHash, timingSafeEqual } from "node:crypto";
import { connection, NextResponse, type NextRequest } from "next/server";
import { sendAllNews } from "@/lib/push-server";

export const maxDuration = 60;

const hash = (text: string) => createHash("sha256").update(text).digest();

/** 매일 한 번 Vercel Cron이 부른다 (vercel.json). CRON_SECRET을 아는 쪽만 부를 수 있다. */
export async function GET(request: NextRequest) {
  await connection();
  const secret = process.env.CRON_SECRET;
  const given = request.headers.get("authorization") ?? "";
  if (!secret || !timingSafeEqual(hash(given), hash(`Bearer ${secret}`))) {
    return new NextResponse(null, { status: 404 });
  }
  const result = await sendAllNews();
  console.log("푸시", JSON.stringify(result));
  return NextResponse.json(result, { headers: { "Cache-Control": "no-store" } });
}
