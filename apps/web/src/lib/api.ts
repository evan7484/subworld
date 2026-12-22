import type { Page, ProductItem, ProductType, SortValue, TypeCount, WorkDetail, WorkSummary } from "./types";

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
  sort?: SortValue;
  page?: number;
  size?: number;
}) {
  return getOrThrow<Page<ProductItem>>("/api/products", params);
}
