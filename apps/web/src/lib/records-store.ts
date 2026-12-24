"use client";

import { useSyncExternalStore } from "react";
import type { NendoroidItem, RecordStatus } from "./types";

/**
 * 넨도로이드 기록의 원본. 로그인하지 않아도 쓰도록 브라우저(localStorage)에 둔다.
 * 로그인하면 RecordSync가 여기 내용을 계정에 백업하고, 다른 기기의 기록을 받아 온다.
 */
export interface LocalRecord {
  /** 목록을 그릴 때 서버에 다시 묻지 않도록 이름·사진을 같이 둔다. */
  item: NendoroidItem;
  status: RecordStatus;
  quantity: number;
  /** 개당 구매가(원) */
  pricePaid: number | null;
  /** "2026-12-01" */
  purchasedOn: string | null;
  memo: string | null;
  updatedAt: string;
  /** 아직 계정에 올리지 않은 변경 */
  dirty?: boolean;
  /** 지운 기록. 계정에서도 지운 뒤에 사라진다. */
  deleted?: boolean;
}

export type RecordMap = Record<string, LocalRecord>;
export type RecordFields = Pick<LocalRecord, "status" | "quantity" | "pricePaid" | "purchasedOn" | "memo">;

const KEY = "subworld:nendoroid-records:v1";
const EMPTY: RecordMap = {};

let cache: RecordMap = EMPTY;
let cacheRaw: string | null = null;
const listeners = new Set<() => void>();

function read(): RecordMap {
  let raw: string | null = null;
  try {
    raw = window.localStorage.getItem(KEY);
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

export function useRecord(number: string): LocalRecord | null {
  const record = useAllRecords()[number];
  return record && !record.deleted ? record : null;
}

export function getAllRecords(): RecordMap {
  return read();
}

export function saveLocalRecord(item: NendoroidItem, fields: RecordFields) {
  write({ ...read(), [item.number]: { item, ...fields, updatedAt: new Date().toISOString(), dirty: true } });
}

export function deleteLocalRecord(number: string) {
  const all = read();
  const existing = all[number];
  if (!existing) return;
  write({ ...all, [number]: { ...existing, deleted: true, dirty: true, updatedAt: new Date().toISOString() } });
}

/**
 * 백업이 끝난 뒤: 계정의 기록으로 바꾸되, 백업하는 사이에 또 고친 것은 남긴다.
 * `pushed`는 이번에 올린 기록의 번호 → 올릴 때의 updatedAt.
 */
export function applyServerRecords(server: LocalRecord[], pushed: Record<string, string>) {
  const current = read();
  const next: RecordMap = {};
  for (const record of server) next[record.item.number] = record;
  for (const [number, record] of Object.entries(current)) {
    if (!record.dirty) continue;
    if (pushed[number] === record.updatedAt) continue;
    next[number] = record;
  }
  write(next);
}
