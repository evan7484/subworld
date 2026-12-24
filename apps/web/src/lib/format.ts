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
