import { getSession, type Session } from "./auth";
import { callInternal } from "./collection";

/**
 * 관리자 확인. 카카오로 로그인했고 회원번호가 ADMIN_KAKAO_IDS(쉼표로 구분)에 있는 사용자만 관리자다.
 * 비어 있으면 관리자가 없다. 제보 처리와 넨도로이드·작품 고치기는 이것만 확인하면 되고, 공개 사이트에서도 된다.
 */
export async function getAdminViewer(): Promise<Session | null> {
  // 설정보다 쿠키를 먼저 읽는다: 그래야 빌드 때의 환경변수로 결과가 굳지 않는다.
  const session = await getSession();
  const ids = (process.env.ADMIN_KAKAO_IDS ?? "").split(",").map((id) => id.trim()).filter(Boolean);
  return session?.kakaoId && ids.includes(session.kakaoId) ? session : null;
}

/**
 * 상품 묶음과 대표 사진까지 고칠 수 있는 관리자. 관리자 API 토큰이 있는 서버(로컬)에서만 있다.
 * 공개 서버에서 고치면 다음 반영 때 덮어써지므로 거기에는 토큰을 두지 않는다. 토큰은 브라우저로 나가지 않는다.
 */
export async function getAdmin(): Promise<Session | null> {
  const admin = await getAdminViewer();
  return process.env.ADMIN_API_TOKEN ? admin : null;
}

/**
 * 공개 서버에서 고친 것. 바로 적용되고, 다음 수집 때 원본에도 들어간다.
 * 로컬은 원본을 직접 고치므로 이 길을 쓰지 않는다.
 */
async function editOnPublicSite(kind: string, target: string, value: string | null, extra: string | null = null): Promise<boolean> {
  return (await callInternal("/catalog-edits", { method: "POST", body: JSON.stringify({ kind, target, value, extra }) })).ok;
}

export async function editNendoroidKorean(number: string, edit: { nameKo: string; seriesKo: string }): Promise<boolean> {
  if (!process.env.ADMIN_API_TOKEN) return editOnPublicSite("NENDOROID_KOREAN", number, edit.nameKo, edit.seriesKo);
  const base = process.env.API_BASE_URL ?? "http://localhost:8080";
  const res = await fetch(new URL(`/api/admin/nendoroids/${encodeURIComponent(number)}`, base), {
    method: "PATCH",
    headers: { "X-Admin-Token": process.env.ADMIN_API_TOKEN ?? "", "Content-Type": "application/json" },
    body: JSON.stringify({ ...edit, workId: null }),
  });
  return res.ok;
}

/** 잘못 묶인 상품을 다른 피규어로 옮긴다. figureId가 null이면 그 상품만의 새 피규어로 떼어낸다. */
export async function moveProductToFigure(productId: number, figureId: number | null): Promise<number | null> {
  const base = process.env.API_BASE_URL ?? "http://localhost:8080";
  const res = await fetch(new URL(`/api/admin/products/${productId}/figure`, base), {
    method: "PUT",
    headers: { "X-Admin-Token": process.env.ADMIN_API_TOKEN ?? "", "Content-Type": "application/json" },
    body: JSON.stringify({ figureId }),
  });
  if (!res.ok) return null;
  return ((await res.json()) as { figure: { id: number } }).figure.id;
}

/** 넨도로이드의 성별을 적는다. null이면 지운다. */
export async function editNendoroidGender(number: string, gender: string | null): Promise<boolean> {
  if (!process.env.ADMIN_API_TOKEN) return editOnPublicSite("NENDOROID_GENDER", number, gender);
  const base = process.env.API_BASE_URL ?? "http://localhost:8080";
  const res = await fetch(new URL(`/api/admin/nendoroids/${encodeURIComponent(number)}/gender`, base), {
    method: "PUT",
    headers: { "X-Admin-Token": process.env.ADMIN_API_TOKEN ?? "", "Content-Type": "application/json" },
    body: JSON.stringify({ gender }),
  });
  return res.ok;
}

/** 작품의 장르를 정한다. null이면 지운다. */
export async function editWorkGenre(workId: number, genre: string | null): Promise<boolean> {
  if (!process.env.ADMIN_API_TOKEN) return editOnPublicSite("WORK_GENRE", String(workId), genre);
  const base = process.env.API_BASE_URL ?? "http://localhost:8080";
  const res = await fetch(new URL(`/api/admin/works/${workId}/genre`, base), {
    method: "PUT",
    headers: { "X-Admin-Token": process.env.ADMIN_API_TOKEN ?? "", "Content-Type": "application/json" },
    body: JSON.stringify({ genre }),
  });
  return res.ok;
}

/** 작품의 대표 사진을 그 작품 상품의 사진으로 정한다. productId가 null이면 다시 자동으로 고른다. */
export async function editWorkImage(workId: number, productId: number | null): Promise<boolean> {
  const base = process.env.API_BASE_URL ?? "http://localhost:8080";
  const res = await fetch(new URL(`/api/admin/works/${workId}/image`, base), {
    method: "PUT",
    headers: { "X-Admin-Token": process.env.ADMIN_API_TOKEN ?? "", "Content-Type": "application/json" },
    body: JSON.stringify({ productId }),
  });
  return res.ok;
}
