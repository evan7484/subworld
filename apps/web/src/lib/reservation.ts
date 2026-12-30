import type { LocalRecord } from "./records-store";
import type { Reservation } from "./types";

export const NO_RESERVATION: Reservation = { shop: null, releaseMonth: null, releaseByHand: false, deposit: null };

/** 구매처 칸의 추천 목록. 우리가 모으는 쇼핑몰이고, 다른 곳은 직접 적는다. */
export const SHOP_NAMES = [
  "도키도키굿즈",
  "피규어팜",
  "매니아하우스",
  "피규어프레소",
  "래빗츠컴퍼니",
  "코믹스아트",
  "애니메이트 코리아",
  "아트플렉스",
  "대철이네 가챠",
  "라프텔 스토어",
  "도프레코드",
  "LP랜드",
];

const MONTH = /^20\d{2}-(0[1-9]|1[0-2])$/;

/** "2027-03", "2027.3", "27년 3월" → "2027-03". 못 읽으면 null. 달 고르기가 없는 브라우저에서는 글로 적는다. */
export function monthFrom(text: string): string | null {
  const m = /^\s*(20\d{2}|\d{2})\s*[-./년]\s*(\d{1,2})\s*월?\s*$/.exec(text);
  if (!m) return null;
  const month = `${m[1].length === 2 ? `20${m[1]}` : m[1]}-${m[2].padStart(2, "0")}`;
  return MONTH.test(month) ? month : null;
}

/** 브라우저가 보낸 값을 믿지 않고 형식을 맞춘다. */
export function reservationFrom(value: unknown): Reservation {
  const r = (value && typeof value === "object" ? value : {}) as Partial<Record<keyof Reservation, unknown>>;
  const releaseMonth = typeof r.releaseMonth === "string" && MONTH.test(r.releaseMonth) ? r.releaseMonth : null;
  const deposit = r.deposit;
  return {
    shop: typeof r.shop === "string" ? r.shop.trim().slice(0, 50) || null : null,
    releaseMonth,
    releaseByHand: r.releaseByHand === true && releaseMonth !== null,
    deposit: typeof deposit === "number" && Number.isInteger(deposit) && deposit >= 0 && deposit <= 1_000_000_000 ? deposit : null,
  };
}

/** 앞으로 낼 돈. 가격을 적지 않았으면 알 수 없어 null. */
export function remainingOf(record: LocalRecord): number | null {
  if (record.pricePaid === null) return null;
  return Math.max(0, record.pricePaid * record.quantity - (record.reservation?.deposit ?? 0));
}
