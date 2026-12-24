import type {
  NendoroidDetail,
  NendoroidItem,
  Page,
  ProductDetail,
  ProductItem,
  ProductType,
  ReleaseMonth,
  SortValue,
  TypeCount,
  WorkDetail,
  WorkSummary,
} from "./types";

const API_BASE_URL = process.env.API_BASE_URL ?? "http://localhost:8080";

type Params = Record<string, string | number | undefined>;

/** @returns 404면 null. 그 밖의 실패는 던져서 error.tsx가 받는다. */
async function get<T>(path: string, params: Params = {}): Promise<T | null> {
  const url = new URL(path, API_BASE_URL);
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== "") url.searchParams.set(key, String(value));
  }
  const res = await fetch(url);
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`API ${res.status}: ${url.pathname}`);
  return (await res.json()) as T;
}

async function getOrThrow<T>(path: string, params?: Params): Promise<T> {
  const data = await get<T>(path, params);
  if (data === null) throw new Error(`API 404: ${path}`);
  return data;
}

export function fetchWorks(params: { q?: string; page?: number; size?: number }) {
  return getOrThrow<Page<WorkSummary>>("/api/works", params);
}

export function fetchWork(id: number) {
  return get<WorkDetail>(`/api/works/${id}`);
}

export function fetchTypes() {
  return getOrThrow<TypeCount[]>("/api/types");
}

export function fetchProducts(params: {
  workId?: number;
  type?: ProductType;
  q?: string;
  /** "2027-07" 형식 */
  releaseMonth?: string;
  /** 최근 30일 안에 가격이 내린 상품만 */
  dropped?: boolean;
  sort?: SortValue | "price_changed";
  page?: number;
  size?: number;
}) {
  const { dropped, ...rest } = params;
  return getOrThrow<Page<ProductItem>>("/api/products", { ...rest, dropped: dropped ? "true" : undefined });
}

export function fetchProduct(id: number) {
  return get<ProductDetail>(`/api/products/${id}`);
}

/** 발매 월별 상품 수. from("2027-01")을 생략하면 이번 달부터. */
export function fetchReleaseMonths(from?: string) {
  return getOrThrow<ReleaseMonth[]>("/api/releases", { from });
}

export function fetchNendoroids(params: {
  q?: string;
  workId?: number;
  missingKo?: boolean;
  sort?: "number_desc" | "number_asc";
  page?: number;
  size?: number;
}) {
  const { missingKo, ...rest } = params;
  return getOrThrow<Page<NendoroidItem>>("/api/nendoroids", { ...rest, missingKo: missingKo ? "true" : undefined });
}

export function fetchNendoroid(number: string) {
  return get<NendoroidDetail>(`/api/nendoroids/${encodeURIComponent(number)}`);
}

/** 작품별 넨도로이드 수. 수집률의 분모로 쓴다. */
export function fetchNendoroidSeries() {
  return getOrThrow<{ series: string; total: number }[]>("/api/nendoroids/series");
}
