import { getSession, type Session } from "./auth";

/**
 * 관리자 확인. 카카오로 로그인했고 회원번호가 ADMIN_KAKAO_IDS(쉼표로 구분)에 있는 사용자만 관리자다.
 * 비어 있으면 관리자가 없다. 제보를 보고 처리하는 화면은 이것만 확인한다.
 */
export async function getAdminViewer(): Promise<Session | null> {
  // 설정보다 쿠키를 먼저 읽는다: 그래야 빌드 때의 환경변수로 결과가 굳지 않는다.
  const session = await getSession();
  const ids = (process.env.ADMIN_KAKAO_IDS ?? "").split(",").map((id) => id.trim()).filter(Boolean);
  return session?.kakaoId && ids.includes(session.kakaoId) ? session : null;
}

/**
 * 상품 데이터를 고칠 수 있는 관리자. 관리자 API 토큰이 있는 서버(로컬)에서만 있다.
 * 공개 서버에서 고치면 다음 반영 때 덮어써지므로 거기에는 토큰을 두지 않는다. 토큰은 브라우저로 나가지 않는다.
 */
export async function getAdmin(): Promise<Session | null> {
  const admin = await getAdminViewer();
  return process.env.ADMIN_API_TOKEN ? admin : null;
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
