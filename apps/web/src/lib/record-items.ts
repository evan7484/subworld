import { nendoroidNumberLabel } from "./format";
import type { NendoroidItem } from "./types";

/**
 * 기록을 남길 수 있는 대상 하나. 넨도 도감의 한 종이거나 피규어 도감의 한 종이다.
 * 기록과 함께 브라우저에 저장되므로 목록을 그리는 데 필요한 것만 담는다.
 */
export type RecordKind = "nendoroid" | "figure";

export interface RecordItem {
  /** "n:2996" (넨도로이드 번호) 또는 "f:26270" (피규어 ID) */
  key: string;
  kind: RecordKind;
  name: string;
  /** 이름이 일본어인지 (한글 이름을 아직 못 찾은 넨도로이드) */
  ja?: boolean;
  series: string | null;
  imageUrl: string | null;
  href: string;
  /** 사진 위에 붙는 번호표 ("No.2996"). 피규어에는 없다 */
  tag: string | null;
}

export const RECORD_KIND_LABEL: Record<RecordKind, string> = { nendoroid: "넨도로이드", figure: "피규어" };

export function nendoroidRecordItem(n: Pick<NendoroidItem, "number" | "name" | "nameKo" | "series" | "imageUrl">): RecordItem {
  return {
    key: `n:${n.number}`,
    kind: "nendoroid",
    name: n.name,
    ja: n.nameKo ? undefined : true,
    series: n.series,
    imageUrl: n.imageUrl,
    href: `/nendoroids/${n.number}`,
    tag: nendoroidNumberLabel(n.number),
  };
}

export function figureRecordItem(f: { id: number; name: string; imageUrl: string | null; series: string | null }): RecordItem {
  return {
    key: `f:${f.id}`,
    kind: "figure",
    name: f.name,
    series: f.series,
    imageUrl: f.imageUrl,
    href: `/figures/${f.id}`,
    tag: null,
  };
}

const NENDOROID_KEY = /^n:([0-9a-z-]{1,10})$/;
const FIGURE_KEY = /^f:([1-9]\d{0,17})$/;

/** 기록 키를 풀어 종류와 ID를 얻는다. 형식이 틀리면 null. */
export function parseRecordKey(key: unknown): { kind: RecordKind; id: string } | null {
  if (typeof key !== "string") return null;
  const n = NENDOROID_KEY.exec(key);
  if (n) return { kind: "nendoroid", id: n[1] };
  const f = FIGURE_KEY.exec(key);
  return f ? { kind: "figure", id: f[1] } : null;
}
