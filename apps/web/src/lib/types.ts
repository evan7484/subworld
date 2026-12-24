export const PRODUCT_TYPES = ["FIGURE", "GOODS", "CD", "LP", "BLURAY", "BOOK", "ETC"] as const;
export type ProductType = (typeof PRODUCT_TYPES)[number];

/** 종류별 색. 카드의 종류 표시와 색인 탭이 같은 색을 쓴다. */
export const TYPE_COLOR: Record<ProductType, string> = {
  FIGURE: "#6B3FE8",
  GOODS: "#E4215F",
  CD: "#0B8A96",
  LP: "#171A3A",
  BLURAY: "#2458E6",
  BOOK: "#B85F00",
  ETC: "#5B5F85",
};

export const TYPE_LABEL: Record<ProductType, string> = {
  FIGURE: "피규어",
  GOODS: "굿즈",
  CD: "CD",
  LP: "LP",
  BLURAY: "블루레이·DVD",
  BOOK: "도서",
  ETC: "기타",
};

export function typeSlug(type: ProductType): string {
  return type.toLowerCase();
}

export function typeFromSlug(slug: string | undefined): ProductType | undefined {
  const upper = slug?.toUpperCase();
  return PRODUCT_TYPES.find((t) => t === upper);
}

export const SORTS = [
  { value: "latest", label: "새로 들어온 순" },
  { value: "price_asc", label: "낮은 가격순" },
  { value: "price_desc", label: "높은 가격순" },
] as const;
export type SortValue = (typeof SORTS)[number]["value"];

export function sortFrom(value: string | undefined): SortValue {
  return SORTS.find((s) => s.value === value)?.value ?? "latest";
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface WorkSummary {
  id: number;
  title: string;
  imageUrl: string | null;
  productCount: number;
}

export interface TypeCount {
  type: ProductType;
  label: string;
  count: number;
}

export interface WorkDetail extends WorkSummary {
  types: TypeCount[];
}

export interface ProductItem {
  id: number;
  title: string;
  type: ProductType;
  typeLabel: string;
  subCategory: string | null;
  price: number | null;
  /** 가격이 마지막으로 바뀌기 직전의 가격 */
  previousPrice: number | null;
  priceChangedAt: string | null;
  /** 상품명에서 읽은 발매 예정 월 ("2027-07") */
  releaseMonth: string | null;
  preorder: boolean;
  imageUrl: string | null;
  productUrl: string;
  source: { id: string; name: string };
  work: { id: number; title: string } | null;
  firstSeenAt: string;
  lastSeenAt: string;
}

export interface ProductDetail {
  product: ProductItem;
  /** 가격이 바뀐 시점들, 오래된 순 */
  prices: { price: number; at: string }[];
}

export interface ReleaseMonth {
  month: string;
  count: number;
}

export interface NendoroidItem {
  /** 상자에 적힌 번호 ("407", "167b", "1118-dx") */
  number: string;
  /** 한글 이름이 있으면 한글, 없으면 일본어 */
  name: string;
  nameKo: string | null;
  nameJa: string;
  series: string | null;
  work: { id: number; title: string } | null;
  imageUrl: string | null;
  /** 일본 정가(엔) */
  priceYen: number | null;
  releaseMonth: string | null;
}

export interface NendoroidOffer {
  productId: number;
  title: string;
  price: number | null;
  productUrl: string;
  source: { id: string; name: string };
  preorder: boolean;
}

export interface NendoroidDetail {
  nendoroid: NendoroidItem;
  seriesJa: string | null;
  seriesKo: string | null;
  koManual: boolean;
  rerelease: string | null;
  sculptor: string | null;
  officialUrl: string;
  offers: NendoroidOffer[];
}

export const RECORD_STATUSES = ["OWNED", "WISH", "PREORDER"] as const;
export type RecordStatus = (typeof RECORD_STATUSES)[number];

export const RECORD_LABEL: Record<RecordStatus, string> = { OWNED: "보유", WISH: "찜", PREORDER: "예약" };

export const RECORD_COLOR: Record<RecordStatus, string> = { OWNED: "#0B8A96", WISH: "#E4215F", PREORDER: "#6B3FE8" };

export function recordStatusFrom(value: string | undefined): RecordStatus | undefined {
  const upper = value?.toUpperCase();
  return RECORD_STATUSES.find((s) => s === upper);
}

export interface NendoroidRecord {
  nendoroid: NendoroidItem;
  status: RecordStatus;
  quantity: number;
  /** 개당 구매가(원) */
  pricePaid: number | null;
  /** "2026-12-01" */
  purchasedOn: string | null;
  memo: string | null;
  updatedAt: string;
}

export interface CollectionStats {
  ownedKinds: number;
  ownedQuantity: number;
  wish: number;
  preorder: number;
  totalSpent: number;
  catalogSize: number;
  series: { series: string; owned: number; total: number }[];
}
