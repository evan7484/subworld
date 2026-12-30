import { NO_DETAILS, type LocalRecord, type RecordFields } from "./records-store";
import { monthFrom, reservationFrom } from "./reservation";
import { RECORD_LABEL, RECORD_STATUSES, type RecordStatus } from "./types";

/** 옮겨 올 기록 하나. 아직 도감과 맞춰 보기 전이다. */
export interface Incoming {
  kind: "nendoroid" | "figure";
  /** 넨도로이드 번호("407", "3266-dx") 또는 서브월드의 피규어 번호 */
  id: string;
  fields: RecordFields;
}

export interface Parsed {
  found: Incoming[];
  /** 넨도로이드 돌처럼 우리 도감과 번호로 이을 수 없는 줄 수 */
  unsupported: number;
}

const COLUMNS = {
  status: /^상태/,
  kind: /^종류/,
  number: /^(넨도(로이드)?\s*)?번호|^no\.?$/i,
  price: /^(개당\s*)?(구매\s*가|구입\s*가|가격)/,
  quantity: /^(수량|개수)/,
  date: /^(구매|구입)\s*(일|날짜)/,
  memo: /^(메모|비고)/,
  shop: /^(구매|구입)\s*처/,
  month: /^발매\s*예정/,
  deposit: /^미리 낸/,
  figure: /^서브월드 번호/,
} as const;

type Column = keyof typeof COLUMNS;

/** 내려받는 파일의 칸. 위의 이름으로 다시 읽을 수 있어야 한다. */
const HEADER = ["상태", "종류", "번호", "이름", "작품", "수량", "구매가", "구매일", "메모", "구매처", "발매 예정 월", "미리 낸 돈", "서브월드 번호"];

function wholeNumber(text: string | undefined, max: number): number | null {
  const digits = (text ?? "").replace(/[\s,원₩]/g, "");
  if (!/^\d+(\.\d+)?$/.test(digits)) return null;
  const n = Math.round(Number(digits));
  return n <= max ? n : null;
}

/** "2026-12-01", "2026. 12. 1.", 또는 엑셀이 날짜를 적는 방식(1899-12-30부터 센 날수) */
function dateFrom(text: string | undefined): string | null {
  if (!text) return null;
  const m = /^(20\d{2})\s*[-./년]\s*(\d{1,2})\s*[-./월]\s*(\d{1,2})/.exec(text);
  const serial = /^\d{5}(\.\d+)?$/.test(text) ? Math.floor(Number(text)) : null;
  const time = m ? Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3])) : serial !== null ? Date.UTC(1899, 11, 30 + serial) : null;
  return time === null ? null : new Date(time).toISOString().slice(0, 10);
}

/** 같은 것을 여러 줄에 적은 파일도 있다 (두 개 가진 것을 두 줄로). 수량을 더하고, 값이 다르면 평균을 쓰고 메모에 남긴다. */
function merge(rows: Incoming[], prices: Map<Incoming, number | null>): Incoming[] {
  const groups = new Map<string, Incoming[]>();
  for (const row of rows) {
    const key = `${row.kind}:${row.id}`;
    groups.set(key, [...(groups.get(key) ?? []), row]);
  }
  return [...groups.values()].map((group) => {
    // 가진 것과 찜이 함께 있으면 가진 것으로 본다.
    const order: RecordStatus[] = ["OWNED", "PREORDER", "WISH"];
    const status = order.find((s) => group.some((r) => r.fields.status === s))!;
    const same = group.filter((r) => r.fields.status === status);
    if (same.length === 1) return same[0];
    const known = same.flatMap((r) => Array<number>(r.fields.quantity).fill(prices.get(r) ?? -1)).filter((p) => p >= 0);
    const different = new Set(known).size > 1;
    const memo = [...same.map((r) => r.fields.memo), different && `구매가 ${known.map((p) => `${p.toLocaleString("ko-KR")}원`).join(", ")}`];
    return {
      ...same[0],
      fields: {
        ...same[0].fields,
        quantity: Math.min(99, same.reduce((sum, r) => sum + r.fields.quantity, 0)),
        pricePaid: known.length > 0 ? Math.round(known.reduce((a, b) => a + b, 0) / known.length) : null,
        memo: memo.filter(Boolean).join(" / ").slice(0, 500) || null,
      },
    };
  });
}

/**
 * 엑셀에서 기록을 읽는다. 서브월드와 gsinfoproject에서 내려받은 파일, 그리고 첫 줄에 "번호"라고 적은 직접 만든 표를 안다.
 * @returns 번호 칸을 못 찾으면 null
 */
export function recordsFromRows(rows: string[][]): Parsed | null {
  const at = rows.slice(0, 10).findIndex((row) => row.some((cell) => COLUMNS.number.test(cell)));
  if (at < 0) return null;
  const columns = Object.fromEntries(
    Object.entries(COLUMNS).map(([name, pattern]) => [name, rows[at].findIndex((cell) => pattern.test(cell))]),
  ) as Record<Column, number>;
  const ours = columns.figure >= 0;
  const found: Incoming[] = [];
  const prices = new Map<Incoming, number | null>();
  let unsupported = 0;
  for (const row of rows.slice(at + 1)) {
    const cell = (name: Column) => (columns[name] < 0 ? undefined : row[columns[name]]);
    const figure = cell("figure");
    const number = numberFrom(cell("number"));
    const kind = cell("kind") ?? "";
    if (!figure && !number) continue;
    if (!figure && kind !== "" && !/^(NEN|넨도|넨도로이드)$/i.test(kind)) {
      unsupported++;
      continue;
    }
    const status = RECORD_STATUSES.find((s) => RECORD_LABEL[s] === cell("status")) ?? "OWNED";
    // 다른 곳의 파일은 값을 안 적은 것도 0으로 적는다.
    const price = wholeNumber(cell("price"), 100_000_000);
    const pricePaid = price === 0 && !ours ? null : price;
    const month = monthFrom(cell("month") ?? "");
    const reservation = reservationFrom({
      shop: cell("shop"),
      releaseMonth: month,
      releaseByHand: month !== null,
      deposit: wholeNumber(cell("deposit"), 1_000_000_000),
    });
    const record: Incoming = {
      kind: figure ? "figure" : "nendoroid",
      id: figure || number!,
      fields: {
        status,
        quantity: Math.min(99, Math.max(1, wholeNumber(cell("quantity"), 99) ?? 1)),
        pricePaid,
        purchasedOn: dateFrom(cell("date")),
        memo: cell("memo")?.slice(0, 500) || null,
        reservation: reservation.shop || reservation.releaseMonth || reservation.deposit !== null ? reservation : null,
      },
    };
    prices.set(record, pricePaid);
    found.push(record);
  }
  return { found: merge(found, prices), unsupported };
}

function numberFrom(text: string | undefined): string | null {
  const number = (text ?? "").toLowerCase().replace(/^no\.?\s*/, "").trim();
  return /^\d{1,4}[a-z]?(-[a-z0-9]{1,4})?$/.test(number) ? number : null;
}

/**
 * gsinfoproject의 목록을 복사한 글: "WISH 3225 [3225] 이름 ...". 그곳의 엑셀에는 가진 것만 들어 있어 찜과 예약은 이렇게 옮긴다.
 * 표시가 없는 것은 담지 않은 상품이므로 뺀다.
 */
export function recordsFromText(text: string): Parsed {
  const found = [...text.matchAll(/((?:\b(?:OWN|WISH|PRE)\s+)+)(?:[0-9A-Za-z-]+\s+)?\[([0-9A-Za-z-]+)\]/g)].flatMap(([, marks, raw]) => {
    const id = numberFrom(raw);
    const status: RecordStatus = marks.includes("OWN") ? "OWNED" : marks.includes("PRE") ? "PREORDER" : "WISH";
    return id ? [{ kind: "nendoroid" as const, id, fields: { ...NO_DETAILS, status } }] : [];
  });
  return { found: [...new Map(found.map((r) => [r.id, r])).values()], unsupported: 0 };
}

/** 도감에서 찾아볼 표기들. "406-a"와 "406a"처럼 사이트마다 다르게 적는 것이 있다. */
export function spellings(number: string): string[] {
  return [...new Set([number, number.replace(/-([a-z])$/, "$1"), number.replace(/(\d)([a-z])$/, "$1-$2")])];
}

/** 내려받을 표. 다시 올리면 그대로 돌아온다. */
export function rowsOf(records: LocalRecord[]): (string | number | null)[][] {
  return [
    HEADER,
    ...records.map(({ item, status, quantity, pricePaid, purchasedOn, memo, reservation }) => {
      const id = item.key.slice(2);
      const nendoroid = item.kind === "nendoroid";
      return [
        RECORD_LABEL[status],
        nendoroid ? "넨도로이드" : "피규어",
        nendoroid ? id.toUpperCase() : null,
        item.name,
        item.series,
        quantity,
        pricePaid,
        purchasedOn,
        memo,
        reservation?.shop ?? null,
        reservation?.releaseMonth ?? null,
        reservation?.deposit ?? null,
        nendoroid ? null : id,
      ];
    }),
  ];
}
