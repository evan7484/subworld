import { SITE_URL } from "./contact";
import { FEEDBACK_LABEL, REASON_LABEL, type FeedbackKind, type FeedbackReason } from "./feedback";

/**
 * 새 제보가 왔다고 디스코드로 알린다. DISCORD_WEBHOOK_URL이 없으면 하지 않는다.
 * 보낸 사람이 적은 내용은 다른 회사 서버로 넘기지 않고, 무엇이 왔는지와 볼 곳만 보낸다.
 */
export async function notifyFeedback(kind: FeedbackKind, reason?: FeedbackReason): Promise<void> {
  const url = process.env.DISCORD_WEBHOOK_URL;
  if (!url) return;
  const what = reason ? `${FEEDBACK_LABEL[kind]} (${REASON_LABEL[reason]})` : FEEDBACK_LABEL[kind];
  try {
    const res = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        content: `서브월드에 새 제보가 왔습니다: **${what}**\n${SITE_URL}/admin/feedback`,
        allowed_mentions: { parse: [] },
      }),
      signal: AbortSignal.timeout(5000),
    });
    if (!res.ok) console.error(`디스코드 알림 실패 ${res.status}`);
  } catch (error) {
    // 오류 메시지에 웹훅 주소가 섞여 나올 수 있어 종류만 남긴다.
    console.error("디스코드 알림 실패", error instanceof Error ? error.name : "");
  }
}
