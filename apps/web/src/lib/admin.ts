import { getSession, type Session } from "./auth";

/**
 * 관리자 확인. ADMIN_USER_IDS(쉼표로 구분한 사용자 ID)에 든 로그인 사용자만 관리자다.
 * 관리자 API 토큰은 서버에만 있고 브라우저로 나가지 않는다.
 */
export async function getAdmin(): Promise<Session | null> {
  const ids = (process.env.ADMIN_USER_IDS ?? "").split(",").map((id) => id.trim()).filter(Boolean);
  if (ids.length === 0 || !process.env.ADMIN_API_TOKEN) return null;
  const session = await getSession();
  return session && ids.includes(String(session.userId)) ? session : null;
}

export async function editNendoroidKorean(number: string, edit: { nameKo: string; seriesKo: string }): Promise<boolean> {
  const base = process.env.API_BASE_URL ?? "http://localhost:8080";
  const res = await fetch(new URL(`/api/admin/nendoroids/${encodeURIComponent(number)}`, base), {
    method: "PATCH",
    headers: { "X-Admin-Token": process.env.ADMIN_API_TOKEN ?? "", "Content-Type": "application/json" },
    body: JSON.stringify({ ...edit, workId: null }),
  });
  return res.ok;
}
