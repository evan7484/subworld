import { connection, NextResponse, type NextRequest } from "next/server";
import { isCron } from "@/lib/cron";
import { sendAllNews } from "@/lib/push-server";

export const maxDuration = 60;

/** 매일 한 번 Vercel Cron이 부른다 (vercel.json). */
export async function GET(request: NextRequest) {
  await connection();
  if (!isCron(request)) return new NextResponse(null, { status: 404 });
  const result = await sendAllNews();
  console.log("푸시", JSON.stringify(result));
  return NextResponse.json(result, { headers: { "Cache-Control": "no-store" } });
}
