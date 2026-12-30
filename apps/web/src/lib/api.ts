import type {
  Facets,
  FigureClass,
  FigureDetail,
  FigureItem,
  FigureKind,
  NendoroidDetail,
  NendoroidGender,
  NendoroidItem,
  Page,
  ProductDetail,
  ProductItem,
  ProductType,
  ReleaseMonth,
  RelatedSearch,
  ProductSort,
  SortValue,
  TypeCount,
  WorkDetail,
  WorkGenre,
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
  const token = process.env.INTERNAL_API_TOKEN;
  const res = await fetch(url, token ? { headers: { "X-Internal-Token": token } } : undefined);
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`API ${res.status}: ${url.pathname}`);
  return (await res.json()) as T;
}

async function getOrThrow<T>(path: string, params?: Params): Promise<T> {
  const data = await get<T>(path, params);
  if (data === null) throw new Error(`API 404: ${path}`);
  return data;
}

export function fetchWorks(params: {
  q?: string;
  genre?: WorkGenre;
  /** 장르를 아직 정하지 않은 것만 (관리자용) */
  missingGenre?: boolean;
  /** 장르가 추정값이고 아직 확인하지 않은 것만 (관리자용) */
  guessedGenre?: boolean;
  page?: number;
  size?: number;
}) {
  const { missingGenre, guessedGenre, ...rest } = params;
  return getOrThrow<Page<WorkSummary>>("/api/works", {
    ...rest,
    missingGenre: missingGenre ? "true" : undefined,
    guessedGenre: guessedGenre ? "true" : undefined,
  });
}

/** 상품 목록 필터에 쓸 제조사·쇼핑몰 선택지. */
export function fetchFacets(params: { workId?: number; type?: ProductType }) {
  return getOrThrow<Facets>("/api/products/facets", params);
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
  /** true: 넨도로이드 상품만, false: 넨도로이드를 뺀 나머지 */
  nendoroid?: boolean;
  /** true: 가챠만, false: 가챠를 뺀 나머지 */
  gacha?: boolean;
  /** 작품의 장르 */
  genre?: WorkGenre;
  maker?: string;
  figureClass?: FigureClass;
  /** 쇼핑몰 id */
  source?: string;
  minPrice?: number;
  maxPrice?: number;
  sort?: ProductSort | "price_changed" | "relevance";
  page?: number;
  size?: number;
}) {
  const { dropped, nendoroid, gacha, ...rest } = params;
  return getOrThrow<Page<ProductItem>>("/api/products", {
    ...rest,
    dropped: dropped ? "true" : undefined,
    nendoroid: nendoroid === undefined ? undefined : String(nendoroid),
    gacha: gacha === undefined ? undefined : String(gacha),
  });
}

/** 피규어 도감: 같은 피규어를 하나로 묶은 목록. 넨도로이드는 들어 있지 않다. */
export function fetchFigures(params: {
  q?: string;
  workId?: number;
  /** 기본은 피규어. NENDOROID_DOLL이면 넨도로이드 돌만 */
  kind?: FigureKind;
  sort?: SortValue;
  page?: number;
  size?: number;
}) {
  return getOrThrow<Page<FigureItem>>("/api/figures", params);
}

/** 검색 화면에 곁들일 관련 작품과 검색어. */
export function fetchRelated(q: string) {
  return getOrThrow<RelatedSearch>("/api/search/related", { q });
}

/** 검색 엔진에 알릴 화면들. */
export function fetchSitemap() {
  return getOrThrow<{ works: number[]; nendoroids: string[]; figures: number[] }>("/api/sitemap");
}

/** 검색창 자동완성에 쓸 작품과 캐릭터 이름 전부. */
export function fetchSearchNames() {
  return getOrThrow<{ label: string; workId: number; work: string | null; products: number; nicknames: string[] }[]>(
    "/api/search/names",
  );
}

export function fetchFigure(id: number) {
  return get<FigureDetail>(`/api/figures/${id}`);
}

export function fetchProduct(id: number) {
  return get<ProductDetail>(`/api/products/${id}`);
}

/** 발매 월별 상품 수. from("2027-01")을 생략하면 이번 달부터. */
export function fetchReleaseMonths(from: string | undefined, gacha: boolean) {
  return getOrThrow<ReleaseMonth[]>("/api/releases", { from, gacha: String(gacha) });
}

export function fetchNendoroids(params: {
  q?: string;
  workId?: number;
  missingKo?: boolean;
  /** 한글이 번역한 값이고 아직 확인하지 않은 것만 (관리자 검토용) */
  guessedKo?: boolean;
  gender?: NendoroidGender;
  /** 성별을 아직 적지 않은 것만 (관리자 보정용) */
  missingGender?: boolean;
  /** 성별이 추정값이고 아직 확인하지 않은 것만 (관리자 검토용) */
  guessedGender?: boolean;
  sort?: "number_desc" | "number_asc";
  page?: number;
  size?: number;
}) {
  const { missingKo, guessedKo, missingGender, guessedGender, ...rest } = params;
  return getOrThrow<Page<NendoroidItem>>("/api/nendoroids", {
    ...rest,
    missingKo: missingKo ? "true" : undefined,
    guessedKo: guessedKo ? "true" : undefined,
    missingGender: missingGender ? "true" : undefined,
    guessedGender: guessedGender ? "true" : undefined,
  });
}

/** 번호 여러 개를 한 번에. 없는 번호는 빠진다. */
export async function fetchNendoroidBatch(numbers: string[]): Promise<NendoroidItem[]> {
  return numbers.length === 0 ? [] : getOrThrow<NendoroidItem[]>("/api/nendoroids/batch", { numbers: numbers.join(",") });
}

/** 쇼핑몰 상품명으로 찾은 넨도로이드. 가까운 순서로 여섯까지. */
export function matchNendoroids(title: string): Promise<NendoroidItem[]> {
  return getOrThrow<NendoroidItem[]>("/api/nendoroids/match", { title });
}

/** 앞으로 나올(재판 포함) 넨도로이드. price는 국내 최저가고, 파는 곳이 없으면 null이다. */
export function fetchNendoroidReleases(): Promise<{ month: string; price: number | null; nendoroid: NendoroidItem }[]> {
  return getOrThrow("/api/releases/nendoroids");
}

/** 굿스마일 공식 상품 번호로 찾는다. 두 종이 든 세트면 둘 다 온다. */
export function fetchNendoroidsByProduct(link: { site: string; productId: string; name: string | null }): Promise<NendoroidItem[]> {
  return getOrThrow<NendoroidItem[]>("/api/nendoroids/by-product", { ...link, name: link.name ?? undefined });
}

export async function fetchFigureBatch(ids: string[]): Promise<FigureItem[]> {
  return ids.length === 0 ? [] : getOrThrow<FigureItem[]>("/api/figures/batch", { ids: ids.join(",") });
}

/** 도감 항목의 발매 예정 월. 기록 키("n:3003") → "2027-03". 모르는 것은 빠진다. 없어도 화면은 쓸 수 있으므로 실패하면 비운다. */
export async function fetchItemMonths(keys: string[]): Promise<Record<string, string>> {
  if (keys.length === 0) return {};
  try {
    return await getOrThrow<Record<string, string>>("/api/release-months", { items: keys.join(",") });
  } catch (error) {
    console.error("발매월 조회 실패", error);
    return {};
  }
}

export function fetchNendoroid(number: string) {
  return get<NendoroidDetail>(`/api/nendoroids/${encodeURIComponent(number)}`);
}

/** 작품별 넨도로이드 수. 수집률의 분모로 쓴다. */
export function fetchNendoroidSeries() {
  return getOrThrow<{ series: string; total: number }[]>("/api/nendoroids/series");
}
