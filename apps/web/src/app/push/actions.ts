"use server";

import { clientKey } from "@/lib/client-key";
import { removePush, savePush, type PushKeys, type WatchItem } from "@/lib/push-server";

const MAX_ITEMS = 500;

export async function savePushAction(keys: PushKeys, items: WatchItem[]): Promise<boolean> {
  if (!Array.isArray(items)) return false;
  try {
    const { endpoint, p256dh, auth } = keys;
    const watched = items.slice(0, MAX_ITEMS).map(({ key, wish }) => ({ key: String(key), wish: wish === true }));
    return await savePush({ endpoint: String(endpoint), p256dh: String(p256dh), auth: String(auth) }, watched, await clientKey());
  } catch (error) {
    console.error("알림 저장 실패", error);
    return false;
  }
}

export async function removePushAction(endpoint: string): Promise<boolean> {
  try {
    return await removePush(String(endpoint));
  } catch (error) {
    console.error("알림 해제 실패", error);
    return false;
  }
}
