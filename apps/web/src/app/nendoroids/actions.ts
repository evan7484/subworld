"use server";

import { getSession } from "@/lib/auth";
import { deleteRecord, fetchRecords, saveRecord } from "@/lib/collection";
import type { LocalRecord } from "@/lib/records-store";
import { recordStatusFrom } from "@/lib/types";

export interface RecordChange {
  number: string;
  deleted?: boolean;
  status?: string;
  quantity?: number;
  pricePaid?: number | null;
  purchasedOn?: string | null;
  memo?: string | null;
}

const MAX_CHANGES = 5000;
const PAGE_SIZE = 60;

function valid(change: RecordChange): boolean {
  if (typeof change.number !== "string" || !/^[0-9a-z-]{1,10}$/.test(change.number)) return false;
  if (change.deleted) return true;
  const { quantity, pricePaid, purchasedOn, memo } = change;
  return (
    recordStatusFrom(change.status) !== undefined &&
    Number.isInteger(quantity) &&
    quantity! >= 1 &&
    quantity! <= 99 &&
    (pricePaid == null || (Number.isInteger(pricePaid) && pricePaid >= 0 && pricePaid <= 100_000_000)) &&
    (purchasedOn == null || /^\d{4}-\d{2}-\d{2}$/.test(purchasedOn)) &&
    (memo == null || (typeof memo === "string" && memo.length <= 500))
  );
}

/**
 * 계정 백업. 브라우저에서 바뀐 기록을 올리고, 계정에 있는 전체 기록을 돌려준다.
 * 로그인하지 않았으면 null. 사용자 ID는 세션에서만 얻는다.
 */
export async function syncRecordsAction(changes: RecordChange[]): Promise<LocalRecord[] | null> {
  const session = await getSession();
  if (!session) return null;
  if (!Array.isArray(changes) || changes.length > MAX_CHANGES) throw new Error("잘못된 요청");

  const accepted = changes.filter(valid);
  // API 서버에 한꺼번에 몰리지 않게 8개씩 보낸다.
  for (let i = 0; i < accepted.length; i += 8) {
    await Promise.all(
      accepted.slice(i, i + 8).map((change) =>
        change.deleted
          ? deleteRecord(session.userId, change.number)
          : saveRecord(session.userId, change.number, {
              status: recordStatusFrom(change.status)!,
              quantity: change.quantity!,
              pricePaid: change.pricePaid ?? null,
              purchasedOn: change.purchasedOn ?? null,
              memo: change.memo?.trim() || null,
            }),
      ),
    );
  }

  const records: LocalRecord[] = [];
  for (let page = 1; ; page++) {
    const result = await fetchRecords(session.userId, { page, size: PAGE_SIZE });
    for (const r of result.items) {
      records.push({
        item: r.nendoroid,
        status: r.status,
        quantity: r.quantity,
        pricePaid: r.pricePaid,
        purchasedOn: r.purchasedOn,
        memo: r.memo,
        updatedAt: r.updatedAt,
      });
    }
    if (page >= result.totalPages) break;
  }
  return records;
}
