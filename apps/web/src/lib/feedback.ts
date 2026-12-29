import { callInternal } from "./collection";
import type { Page } from "./types";

export const FEEDBACK_LABEL = { BUG: "버그", SUGGESTION: "건의", PRODUCT: "상품 신고" } as const;
export type FeedbackKind = keyof typeof FEEDBACK_LABEL;

export const REASON_LABEL = {
  PRICE: "가격이 달라요",
  SOLD_OUT: "품절이거나 판매가 끝났어요",
  LINK: "링크가 안 열려요",
  IMAGE: "사진이 다르거나 안 보여요",
  WORK: "작품이나 분류가 틀려요",
  INAPPROPRIATE: "올리면 안 되는 상품이에요",
  OTHER: "그 밖의 문제",
} as const;
export type FeedbackReason = keyof typeof REASON_LABEL;

export const MAX_MESSAGE = 1000;

export interface FeedbackItem {
  id: number;
  kind: FeedbackKind;
  reason: FeedbackReason | null;
  productId: number | null;
  /** 신고할 때의 상품명 */
  productTitle: string | null;
  message: string | null;
  /** 제보한 화면 */
  page: string | null;
  browser: string | null;
  done: boolean;
  createdAt: string;
}

export interface FeedbackSubmit {
  kind: FeedbackKind;
  reason?: FeedbackReason;
  productId?: number;
  message?: string;
  page?: string;
  browser?: string;
  /** 보낸 사람을 가르는 값. 횟수를 셀 때만 쓰이고 저장되지 않는다 */
  client: string;
}

export async function sendFeedback(body: FeedbackSubmit): Promise<"ok" | "limited" | "failed"> {
  const res = await callInternal("/feedback", { method: "POST", body: JSON.stringify(body) });
  return res.ok ? "ok" : res.status === 429 ? "limited" : "failed";
}

/** 아래 셋은 getAdminViewer()로 확인한 뒤에만 부른다. */
export async function fetchFeedback(done: boolean, page = 1): Promise<Page<FeedbackItem>> {
  const res = await callInternal(`/feedback?done=${done}&page=${page}`);
  if (!res.ok) throw new Error(`제보 목록 실패 ${res.status}`);
  return (await res.json()) as Page<FeedbackItem>;
}

export async function setFeedbackDone(id: number, done: boolean): Promise<boolean> {
  return (await callInternal(`/feedback/${id}`, { method: "PUT", body: JSON.stringify({ done }) })).ok;
}

export async function deleteFeedback(id: number): Promise<boolean> {
  return (await callInternal(`/feedback/${id}`, { method: "DELETE" })).ok;
}
