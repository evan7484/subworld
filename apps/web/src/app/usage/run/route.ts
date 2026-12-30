import { connection, NextResponse, type NextRequest } from "next/server";
import { isCron } from "@/lib/cron";
import { reportNeonUsage } from "@/lib/neon-usage";

/** 매일 한 번 Vercel Cron이 부른다 (vercel.json). */
export async function GET(request: NextRequest) {
  await connection();
  if (!isCron(request)) return new NextResponse(null, { status: 404 });
  // 사람이 바로 받아 보고 싶을 때 ?now=1
  const sent = await reportNeonUsage(request.nextUrl.searchParams.has("now"));
  return NextResponse.json({ sent }, { headers: { "Cache-Control": "no-store" } });
}
