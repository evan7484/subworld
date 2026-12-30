"use server";

import { getSession } from "@/lib/auth";
import {
  deleteFigureRecord,
  deleteRecord,
  fetchFigureRecords,
  fetchRecords,
  saveFigureRecord,
  saveRecord,
} from "@/lib/collection";
import { figureRecordItem, nendoroidRecordItem, parseRecordKey } from "@/lib/record-items";
import type { LocalRecord } from "@/lib/records-store";
import { reservationFrom } from "@/lib/reservation";
import { recordStatusFrom, type Reservation } from "@/lib/types";

export interface RecordChange {
  /** "n:2996" 또는 "f:26270" */
  key: string;
  deleted?: boolean;
  status?: string;
  quantity?: number;
  pricePaid?: number | null;
  purchasedOn?: string | null;
  memo?: string | null;
  /** 이 칸을 모르는 예전 화면은 보내지 않는다 (undefined). 그때는 계정의 것을 건드리지 않는다. */
  reservation?: Reservation | null;
  /** 피규어가 도감에 없을 때 쓸 이름·사진·작품명 */
  title?: string | null;
  imageUrl?: string | null;
  series?: string | null;
}

const MAX_CHANGES = 5000;
const PAGE_SIZE = 60;

function text(value: unknown, max: number): string | null {
  return typeof value === "string" && value.trim() !== "" ? value.trim().slice(0, max) : null;
}

function valid(change: RecordChange): boolean {
  if (!parseRecordKey(change.key)) return false;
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

async function push(userId: number, change: RecordChange): Promise<void> {
  const { kind, id } = parseRecordKey(change.key)!;
  if (change.deleted) {
    await (kind === "nendoroid" ? deleteRecord(userId, id) : deleteFigureRecord(userId, id));
    return;
  }
  const edit = {
    status: recordStatusFrom(change.status)!,
    quantity: change.quantity!,
    pricePaid: change.pricePaid ?? null,
    purchasedOn: change.purchasedOn ?? null,
    memo: change.memo?.trim() || null,
    reservation: change.reservation === undefined ? undefined : reservationFrom(change.reservation),
  };
  if (kind === "nendoroid") {
    await saveRecord(userId, id, edit);
  } else {
    await saveFigureRecord(userId, id, {
      ...edit,
      title: text(change.title, 500),
      imageUrl: text(change.imageUrl, 1000),
      series: text(change.series, 200),
    });
  }
}

async function pages<T>(fetchPage: (page: number) => Promise<{ items: T[]; totalPages: number }>): Promise<T[]> {
  const all: T[] = [];
  for (let page = 1; ; page++) {
    const result = await fetchPage(page);
    all.push(...result.items);
    if (page >= result.totalPages) return all;
  }
}

/**
 * 계정 백업. 브라우저에서 바뀐 기록을 올리고, 계정에 있는 전체 기록을 돌려준다.
 * 로그인하지 않았으면 null. 사용자 ID는 세션에서만 얻는다.
 */
export async function syncRecordsAction(changes: RecordChange[]): Promise<LocalRecord[] | null> {
  const session = await getSession();
  if (!session) return null;
  if (!Array.isArray(changes) || changes.length > MAX_CHANGES) throw new Error("잘못된 요청");
  const userId = session.userId;

  const accepted = changes.filter(valid);
  // API 서버에 한꺼번에 몰리지 않게 8개씩 보낸다.
  for (let i = 0; i < accepted.length; i += 8) {
    await Promise.all(accepted.slice(i, i + 8).map((change) => push(userId, change)));
  }

  const [nendoroids, figures] = await Promise.all([
    pages((page) => fetchRecords(userId, { page, size: PAGE_SIZE })),
    pages((page) => fetchFigureRecords(userId, { page, size: PAGE_SIZE })),
  ]);
  return [
    ...nendoroids.map(({ nendoroid, ...fields }) => ({ item: nendoroidRecordItem(nendoroid), ...fields })),
    ...figures.map(({ figureId, title, imageUrl, series, ...fields }) => ({
      item: figureRecordItem({ id: figureId, name: title, imageUrl, series }),
      ...fields,
    })),
  ];
}
