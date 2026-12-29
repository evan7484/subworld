import { connection, NextResponse } from "next/server";
import { fetchSearchNames } from "@/lib/api";
import type { NameRow } from "@/lib/suggest";

/** 검색창이 한 번 받아 두는 이름 목록. 수집할 때만 바뀌므로 CDN에 오래 두고, 요청마다 API를 깨우지 않는다. */
export async function GET() {
  await connection();
  try {
    const rows: NameRow[] = (await fetchSearchNames()).map((n) => [n.label, n.workId, n.work ?? 0, n.products, ...n.nicknames]);
    return NextResponse.json(rows, {
      headers: { "Cache-Control": "public, max-age=3600, s-maxage=21600, stale-while-revalidate=604800" },
    });
  } catch (error) {
    // 추천이 없어도 검색은 된다. 실패는 캐시에 남기지 않는다.
    console.error("검색 추천 목록 실패", error);
    return NextResponse.json([], { status: 503, headers: { "Cache-Control": "no-store" } });
  }
}
