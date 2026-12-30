import type { FigureBackupRecord, NendoroidRecord, Page, RecordStatus, Reservation } from "./types";

/**
 * 계정에 백업한 기록의 API. 기록의 원본은 브라우저에 있고(records-store.ts), 로그인한 사용자만 여기에 올린다. Spring의 /api/internal/** 은 로그인 검사를 하지 않고 내부 토큰만 본다.
 * 그래서 여기 함수에 넘기는 userId는 반드시 getSession()으로 확인한 값이어야 한다.
 */
const API_BASE_URL = process.env.API_BASE_URL ?? "http://localhost:8080";

export async function callInternal(path: string, init: RequestInit = {}): Promise<Response> {
  const token = process.env.INTERNAL_API_TOKEN;
  if (!token) throw new Error("INTERNAL_API_TOKEN이 설정되지 않았습니다");
  return fetch(new URL(`/api/internal${path}`, API_BASE_URL), {
    ...init,
    headers: { "X-Internal-Token": token, "Content-Type": "application/json", ...init.headers },
  });
}

async function json<T>(res: Response, what: string): Promise<T> {
  if (!res.ok) throw new Error(`${what} 실패 ${res.status}`);
  return (await res.json()) as T;
}

export async function upsertUser(provider: string, providerId: string, nickname: string | null) {
  const res = await callInternal("/users", { method: "POST", body: JSON.stringify({ provider, providerId, nickname }) });
  return json<{ id: number; nickname: string | null }>(res, "사용자 등록");
}

/** 회원 탈퇴: 계정과 기록을 모두 지운다. */
export async function deleteUser(userId: number): Promise<void> {
  const res = await callInternal(`/users/${userId}`, { method: "DELETE" });
  if (!res.ok) throw new Error(`탈퇴 실패 ${res.status}`);
}

export async function fetchRecords(userId: number, params: { status?: RecordStatus; page?: number; size?: number }) {
  const query = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) if (value !== undefined) query.set(key, String(value));
  return json<Page<NendoroidRecord>>(await callInternal(`/users/${userId}/records?${query}`), "기록 목록");
}

export interface RecordEdit {
  status: RecordStatus;
  quantity: number;
  pricePaid: number | null;
  purchasedOn: string | null;
  memo: string | null;
  /** 보내지 않으면 계정에 적혀 있던 것이 그대로 남는다 */
  reservation?: Reservation;
}

export async function saveRecord(userId: number, number: string, edit: RecordEdit): Promise<boolean> {
  const res = await callInternal(`/users/${userId}/records/${encodeURIComponent(number)}`, {
    method: "PUT",
    body: JSON.stringify(edit),
  });
  return res.ok;
}

export async function deleteRecord(userId: number, number: string): Promise<void> {
  await callInternal(`/users/${userId}/records/${encodeURIComponent(number)}`, { method: "DELETE" });
}

export async function fetchFigureRecords(userId: number, params: { page?: number; size?: number }) {
  const query = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) if (value !== undefined) query.set(key, String(value));
  return json<Page<FigureBackupRecord>>(await callInternal(`/users/${userId}/figure-records?${query}`), "피규어 기록 목록");
}

/** title·imageUrl·series는 피규어가 도감에 없을 때만 쓰인다. */
export async function saveFigureRecord(
  userId: number,
  figureId: string,
  edit: RecordEdit & { title: string | null; imageUrl: string | null; series: string | null },
): Promise<boolean> {
  const res = await callInternal(`/users/${userId}/figure-records/${figureId}`, { method: "PUT", body: JSON.stringify(edit) });
  return res.ok;
}

export async function deleteFigureRecord(userId: number, figureId: string): Promise<void> {
  await callInternal(`/users/${userId}/figure-records/${figureId}`, { method: "DELETE" });
}
