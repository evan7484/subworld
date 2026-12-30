import { sendNotification } from "web-push";
import { callInternal } from "./collection";
import { SITE_URL } from "./contact";
import { formatPrice } from "./format";
import { parseRecordKey } from "./record-items";

export interface PushKeys {
  endpoint: string;
  p256dh: string;
  auth: string;
}

export interface WatchItem {
  key: string;
  /** 찜이면 true, 예약이면 false (발매만 알린다) */
  wish: boolean;
}

interface News {
  kind: "PRICE" | "ON_SALE" | "RESTOCK" | "RELEASE";
  key: string;
  name: string;
  price: number | null;
  oldPrice: number | null;
}

interface Delivery extends PushKeys {
  id: number;
  news: News[];
}

export async function savePush(keys: PushKeys, items: WatchItem[], client: string): Promise<boolean> {
  return (await callInternal("/push/subscribe", { method: "POST", body: JSON.stringify({ ...keys, items, client }) })).ok;
}

export async function removePush(endpoint: string): Promise<boolean> {
  return (await callInternal("/push/unsubscribe", { method: "POST", body: JSON.stringify({ endpoint }) })).ok;
}

const TITLE = { PRICE: "가격이 내렸어요", ON_SALE: "살 수 있게 됐어요", RESTOCK: "다시 들어왔어요", RELEASE: "이번 달에 나와요" } as const;

function detail(news: News): string {
  if (news.kind === "PRICE") return `${news.name}: ${formatPrice(news.oldPrice)} → ${formatPrice(news.price)}`;
  if ((news.kind === "ON_SALE" || news.kind === "RESTOCK") && news.price !== null) return `${news.name}: ${formatPrice(news.price)}부터`;
  return news.name;
}

function hrefOf(key: string): string {
  const item = parseRecordKey(key);
  if (!item) return "/collection";
  return item.kind === "nendoroid" ? `/nendoroids/${item.id}` : `/figures/${item.id}`;
}

/** 소식이 여러 개여도 알림은 하나만 보낸다. */
export function messageFor(news: News[]): { title: string; body: string; url: string } {
  if (news.length === 1) return { title: TITLE[news[0].kind], body: detail(news[0]), url: hrefOf(news[0].key) };
  const lines = news.slice(0, 3).map((n) => (n.kind === "RELEASE" ? `${detail(n)}: 이번 달 발매` : detail(n)));
  if (news.length > 3) lines.push(`외 ${news.length - 3}개`);
  return { title: `기다리던 상품 소식 ${news.length}개`, body: lines.join("\n"), url: "/collection" };
}

const AT_ONCE = 20;

/** 새 소식을 모두 보낸다. */
export async function sendAllNews(): Promise<{ sent: number; failed: number; gone: number }> {
  const publicKey = process.env.VAPID_PUBLIC_KEY;
  const privateKey = process.env.VAPID_PRIVATE_KEY;
  if (!publicKey || !privateKey) throw new Error("VAPID 키가 설정되지 않았습니다");
  const vapidDetails = { subject: SITE_URL, publicKey, privateKey };
  const result = { sent: 0, failed: 0, gone: 0 };

  for (let after: number | null = 0; after !== null; ) {
    const res = await callInternal(`/push/claim?after=${after}`, { method: "POST" });
    if (!res.ok) throw new Error(`소식 조회 실패 ${res.status}`);
    const batch = (await res.json()) as { deliveries: Delivery[]; next: number | null };
    const gone: number[] = [];
    for (let i = 0; i < batch.deliveries.length; i += AT_ONCE) {
      await Promise.all(
        batch.deliveries.slice(i, i + AT_ONCE).map(async (d) => {
          try {
            await sendNotification(
              { endpoint: d.endpoint, keys: { p256dh: d.p256dh, auth: d.auth } },
              JSON.stringify(messageFor(d.news)),
              { vapidDetails, TTL: 24 * 60 * 60, timeout: 10_000 },
            );
            result.sent++;
          } catch (error) {
            const status = (error as { statusCode?: number }).statusCode;
            // 알림을 껐거나 브라우저를 지웠다. 다시 보내지 않게 지운다.
            if (status === 404 || status === 410) gone.push(d.id);
            else {
              result.failed++;
              console.error("푸시 실패", status ?? (error as Error).name);
            }
          }
        }),
      );
    }
    if (gone.length > 0) await callInternal("/push/gone", { method: "POST", body: JSON.stringify(gone) });
    result.gone += gone.length;
    after = batch.next;
  }
  return result;
}
