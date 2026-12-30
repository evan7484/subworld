"use server";

import { getAdminViewer } from "@/lib/admin";
import { clientKey } from "@/lib/client-key";
import { callInternal } from "@/lib/collection";

/** 조회수를 하나 올린다. 관리자가 본 것은 세지 않는다. 실패해도 화면에는 영향이 없다. */
export async function countViewAction(productId: number): Promise<void> {
  if (!Number.isSafeInteger(productId) || productId <= 0 || (await getAdminViewer())) return;
  try {
    await callInternal(`/products/${productId}/view`, { method: "POST", body: JSON.stringify({ client: await clientKey() }) });
  } catch (error) {
    console.error("조회수 저장 실패", error);
  }
}
