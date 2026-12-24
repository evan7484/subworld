const won = new Intl.NumberFormat("ko-KR");

export function formatPrice(price: number | null): string {
  return price === null ? "가격 확인" : `${won.format(price)}원`;
}

export function formatCount(count: number): string {
  return won.format(count);
}

/** 현재 쿼리에서 일부만 바꾼 href를 만든다. 값이 undefined인 키는 지운다. */
export function hrefWith(
  basePath: string,
  current: Record<string, string | undefined>,
  changes: Record<string, string | number | undefined>,
): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries({ ...current, ...changes })) {
    if (value !== undefined && value !== "") params.set(key, String(value));
  }
  const query = params.toString();
  return query ? `${basePath}?${query}` : basePath;
}

export function first(value: string | string[] | undefined): string | undefined {
  return Array.isArray(value) ? value[0] : value;
}

export function pageFrom(value: string | undefined): number {
  const n = Number(value);
  return Number.isInteger(n) && n > 0 ? n : 1;
}

/** "2027-07" → "2027년 7월" */
export function formatMonth(month: string): string {
  const [year, m] = month.split("-");
  return `${year}년 ${Number(m)}월`;
}

const dateFormat = new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", dateStyle: "medium" });

export function formatDate(iso: string): string {
  return dateFormat.format(new Date(iso));
}

/** 지금이 속한 월을 서울 시간 기준 "2027-07"로. */
export function seoulMonth(date: Date): string {
  const parts = new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Seoul", year: "numeric", month: "2-digit" }).formatToParts(date);
  const pick = (type: string) => parts.find((p) => p.type === type)?.value ?? "";
  return `${pick("year")}-${pick("month")}`;
}

/** 가격이 내렸으면 내린 비율(%)을, 아니면 null을 돌려준다. */
export function dropPercent(price: number | null, previousPrice: number | null): number | null {
  if (price === null || previousPrice === null || previousPrice <= 0 || price >= previousPrice) return null;
  return Math.max(1, Math.round(((previousPrice - price) / previousPrice) * 100));
}

export function formatYen(price: number | null): string {
  return price === null ? "가격 미상" : `${won.format(price)}엔`;
}

/** "1118-dx" → "No.1118-DX" */
export function nendoroidNumberLabel(number: string): string {
  return `No.${number.toUpperCase()}`;
}
