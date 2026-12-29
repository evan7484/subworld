"use server";

import { createHmac } from "node:crypto";
import { headers } from "next/headers";
import { after } from "next/server";
import { MAX_MESSAGE, REASON_LABEL, sendFeedback, type FeedbackReason } from "@/lib/feedback";
import { notifyFeedback } from "@/lib/notify";

export interface FeedbackState {
  ok: boolean;
  message: string;
}

const LIMITED = "잠시 동안 너무 많이 보냈습니다. 10분 뒤 다시 보내 주세요.";
const FAILED = "보내지 못했습니다. 잠시 뒤 다시 시도해 주세요.";

/** 주소를 알아볼 수 없는 값으로 바꾼다. 짧은 시간의 횟수를 셀 때만 쓴다. */
async function clientKey(): Promise<string> {
  const h = await headers();
  const ip = h.get("x-real-ip") ?? h.get("x-forwarded-for")?.split(",")[0].trim() ?? "local";
  return createHmac("sha256", process.env.INTERNAL_API_TOKEN ?? "").update(ip).digest("base64url").slice(0, 22);
}

function text(form: FormData, name: string, max: number): string {
  return String(form.get(name) ?? "").trim().slice(0, max);
}

/** 사람에게는 보이지 않는 칸을 채운 것은 자동 프로그램이다. */
function isBot(form: FormData): boolean {
  return text(form, "website", 10) !== "";
}

async function send(body: Omit<Parameters<typeof sendFeedback>[0], "client">, done: string): Promise<FeedbackState> {
  try {
    const result = await sendFeedback({ ...body, client: await clientKey() });
    // 보낸 사람은 알림을 기다리지 않는다.
    if (result === "ok") after(() => notifyFeedback(body.kind, body.reason));
    return result === "ok" ? { ok: true, message: done } : { ok: false, message: result === "limited" ? LIMITED : FAILED };
  } catch (error) {
    console.error("제보 저장 실패", error);
    return { ok: false, message: FAILED };
  }
}

export async function sendFeedbackAction(_: FeedbackState | null, form: FormData): Promise<FeedbackState> {
  const done = "보내 주셔서 고맙습니다. 확인하고 고치겠습니다.";
  if (isBot(form)) return { ok: true, message: done };
  const kind = form.get("kind") === "SUGGESTION" ? "SUGGESTION" : "BUG";
  const message = text(form, "message", MAX_MESSAGE);
  if (!message) return { ok: false, message: "내용을 적어 주세요." };
  const page = text(form, "page", 300);
  return send(
    {
      kind,
      message,
      page: page.startsWith("/") ? page : undefined,
      browser: kind === "BUG" ? ((await headers()).get("user-agent") ?? undefined) : undefined,
    },
    done,
  );
}

export async function reportProductAction(_: FeedbackState | null, form: FormData): Promise<FeedbackState> {
  const done = "신고를 받았습니다. 확인하고 고치겠습니다.";
  if (isBot(form)) return { ok: true, message: done };
  const productId = Number(form.get("productId"));
  const reason = String(form.get("reason") ?? "");
  const message = text(form, "message", MAX_MESSAGE);
  if (!Number.isInteger(productId) || productId <= 0) return { ok: false, message: FAILED };
  if (!(reason in REASON_LABEL)) return { ok: false, message: "무엇이 이상한지 골라 주세요." };
  if (reason === "OTHER" && !message) return { ok: false, message: "어떤 문제인지 적어 주세요." };
  return send(
    { kind: "PRODUCT", reason: reason as FeedbackReason, productId, message: message || undefined, page: `/products/${productId}` },
    done,
  );
}
