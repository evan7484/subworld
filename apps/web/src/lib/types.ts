export const PRODUCT_TYPES = ["FIGURE", "GOODS", "CD", "LP", "BLURAY", "BOOK", "APPAREL", "ETC"] as const;
export type ProductType = (typeof PRODUCT_TYPES)[number];

/** 종류별 색. 카드의 종류 표시와 색인 탭이 같은 색을 쓴다. */
export const TYPE_COLOR: Record<ProductType, string> = {
  FIGURE: "#6B3FE8",
  GOODS: "#E4215F",
  CD: "#0B8A96",
  LP: "#171A3A",
  BLURAY: "#2458E6",
  BOOK: "#B85F00",
  APPAREL: "#1F8A4C",
  ETC: "#5B5F85",
};

export const TYPE_LABEL: Record<ProductType, string> = {
  FIGURE: "피규어",
  GOODS: "굿즈",
  CD: "CD",
  LP: "LP",
  BLURAY: "블루레이·DVD",
  BOOK: "도서",
  APPAREL: "의류",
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
  imageUrl: string | null;
  productUrl: string;
  source: { id: string; name: string };
  work: { id: number; title: string } | null;
  firstSeenAt: string;
}
