"use client";

import { useSyncExternalStore } from "react";
import { nendoroidRecordItem, type RecordItem } from "./record-items";
import type { NendoroidItem, RecordStatus, Reservation } from "./types";

/**
 * 넨도로이드·피규어 기록의 원본. 로그인하지 않아도 쓰도록 브라우저(localStorage)에 둔다.
 * 로그인하면 RecordSync가 여기 내용을 계정에 백업하고, 다른 기기의 기록을 받아 온다.
 */
export interface LocalRecord {
  /** 목록을 그릴 때 서버에 다시 묻지 않도록 이름·사진을 같이 둔다. */
  item: RecordItem;
  status: RecordStatus;
  quantity: number;
  /** 개당 구매가(원) */
  pricePaid: number | null;
  /** "2026-12-01" */
  purchasedOn: string | null;
  memo: string | null;
  /** 예약 정보가 생기기 전의 기록에는 없다 */
  reservation?: Reservation | null;
  updatedAt: string;
  /** 아직 계정에 올리지 않은 변경 */
  dirty?: boolean;
  /** 지운 기록. 계정에서도 지운 뒤에 사라진다. */
  deleted?: boolean;
}

export type RecordMap = Record<string, LocalRecord>;
export type RecordFields = Pick<LocalRecord, "status" | "quantity" | "pricePaid" | "purchasedOn" | "memo" | "reservation">;
export type RecordDetails = Omit<RecordFields, "status">;

export const NO_DETAILS: RecordDetails = { quantity: 1, pricePaid: null, purchasedOn: null, memo: null, reservation: null };

/** 상태만 바꿀 때 이미 적어 둔 내용을 그대로 옮긴다. */
export function detailsOf({ quantity, pricePaid, purchasedOn, memo, reservation }: LocalRecord): RecordDetails {
  return { quantity, pricePaid, purchasedOn, memo, reservation };
}

const KEY = "subworld:records:v2";
/** 넨도로이드만 기록하던 때의 저장소. 번호가 키였다. */
const OLD_KEY = "subworld:nendoroid-records:v1";
const EMPTY: RecordMap = {};

let cache: RecordMap = EMPTY;
let cacheRaw: string | null = null;
const listeners = new Set<() => void>();

function read(): RecordMap {
  let raw: string | null = null;
  try {
    raw = window.localStorage.getItem(KEY) ?? migrateOld();
  } catch {
    // 저장소를 막아 둔 브라우저: 이 탭에서만 기억한다.
    return cache;
  }
  if (raw === cacheRaw) return cache;
  cacheRaw = raw;
  try {
    const parsed: unknown = raw ? JSON.parse(raw) : null;
    cache = parsed && typeof parsed === "object" ? (parsed as RecordMap) : EMPTY;
  } catch {
    cache = EMPTY;
  }
  return cache;
}

/** 예전 형식의 기록이 있으면 새 형식으로 옮겨 적고 그 내용을 돌려준다. */
function migrateOld(): string | null {
  const old = window.localStorage.getItem(OLD_KEY);
  if (!old) return null;
  const next: RecordMap = {};
  try {
    for (const record of Object.values(JSON.parse(old) as Record<string, Omit<LocalRecord, "item"> & { item: NendoroidItem }>)) {
      const item = nendoroidRecordItem(record.item);
      next[item.key] = { ...record, item };
    }
  } catch {
    return null;
  }
  const raw = JSON.stringify(next);
  window.localStorage.setItem(KEY, raw);
  window.localStorage.removeItem(OLD_KEY);
  return raw;
}

function write(next: RecordMap) {
  cache = next;
  try {
    cacheRaw = JSON.stringify(next);
    window.localStorage.setItem(KEY, cacheRaw);
  } catch {
    cacheRaw = null;
  }
  listeners.forEach((listener) => listener());
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  // 다른 탭에서 바꾼 것도 따라간다.
  const onStorage = (event: StorageEvent) => {
    if (event.key === KEY) listener();
  };
  window.addEventListener("storage", onStorage);
  return () => {
    listeners.delete(listener);
    window.removeEventListener("storage", onStorage);
  };
}

/** 지운 것까지 포함한 전체. 서버 렌더링과 첫 그리기에서는 비어 있다. */
export function useAllRecords(): RecordMap {
  return useSyncExternalStore(subscribe, read, () => EMPTY);
}

export function useRecord(key: string): LocalRecord | null {
  const record = useAllRecords()[key];
  return record && !record.deleted ? record : null;
}

export function getAllRecords(): RecordMap {
  return read();
}

export function saveLocalRecord(item: RecordItem, fields: RecordFields) {
  write({ ...read(), [item.key]: { item, ...fields, updatedAt: new Date().toISOString(), dirty: true } });
}

/** 여러 개를 한꺼번에. 하나씩 저장하면 그때마다 전체를 다시 적어 느리다. */
export function saveLocalRecords(records: { item: RecordItem; fields: RecordFields }[]) {
  const updatedAt = new Date().toISOString();
  write({ ...read(), ...Object.fromEntries(records.map(({ item, fields }) => [item.key, { item, ...fields, updatedAt, dirty: true }])) });
}

export function deleteLocalRecords(keys: string[]) {
  const all = read();
  const updatedAt = new Date().toISOString();
  const gone = keys.filter((key) => all[key]).map((key) => [key, { ...all[key], deleted: true, dirty: true, updatedAt }]);
  write({ ...all, ...Object.fromEntries(gone) });
}

export function deleteLocalRecord(key: string) {
  const all = read();
  const existing = all[key];
  if (!existing) return;
  write({ ...all, [key]: { ...existing, deleted: true, dirty: true, updatedAt: new Date().toISOString() } });
}

/** 계정을 지울 때: 브라우저의 기록을 아직 백업하지 않은 것으로 돌려, 나중에 다시 가입해도 남게 한다. */
export function forgetBackup() {
  const next: RecordMap = {};
  for (const [key, record] of Object.entries(read())) if (!record.deleted) next[key] = { ...record, dirty: true };
  write(next);
}

/**
 * 백업이 끝난 뒤: 계정의 기록으로 바꾸되, 백업하는 사이에 또 고친 것은 남긴다.
 * `pushed`는 이번에 올린 기록의 키 → 올릴 때의 updatedAt.
 */
export function applyServerRecords(server: LocalRecord[], pushed: Record<string, string>) {
  const current = read();
  const next: RecordMap = {};
  for (const record of server) next[record.item.key] = record;
  for (const [key, record] of Object.entries(current)) {
    if (!record.dirty) continue;
    if (pushed[key] === record.updatedAt) continue;
    next[key] = record;
  }
  write(next);
}

/** 계정 백업의 진행 상태. 로그인해 있을 때 RecordSync가 바꾼다. */
export type SyncState = "idle" | "syncing" | "done" | "error";

let syncState: SyncState = "idle";
const syncListeners = new Set<() => void>();

export function setSyncState(next: SyncState) {
  syncState = next;
  syncListeners.forEach((listener) => listener());
}

export function useSyncState(): SyncState {
  return useSyncExternalStore(
    (listener) => {
      syncListeners.add(listener);
      return () => syncListeners.delete(listener);
    },
    () => syncState,
    () => "idle" as SyncState,
  );
}
