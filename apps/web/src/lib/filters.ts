import { first } from "./format";
import { figureClassFrom, genreFrom, type FigureClass, type WorkGenre } from "./types";

/** 상품 목록에 걸 수 있는 조건. 주소의 쿼리(genre, cls, maker, shop, min, max)와 1:1로 대응한다. */
export interface ProductFilters {
  genre?: WorkGenre;
  figureClass?: FigureClass;
  maker?: string;
  /** 쇼핑몰 id */
  shop?: string;
  minPrice?: number;
  maxPrice?: number;
}

const MAX_PRICE = 100_000_000;

function priceFrom(value: string | undefined): number | undefined {
  if (!value) return undefined;
  const n = Number(value.replace(/[,\s원]/g, ""));
  return Number.isInteger(n) && n >= 0 && n <= MAX_PRICE ? n : undefined;
}

export function productFiltersFrom(query: Record<string, string | string[] | undefined>): ProductFilters {
  let minPrice = priceFrom(first(query.min));
  let maxPrice = priceFrom(first(query.max));
  // 거꾸로 넣었으면 바로잡는다.
  if (minPrice !== undefined && maxPrice !== undefined && minPrice > maxPrice) {
    [minPrice, maxPrice] = [maxPrice, minPrice];
  }
  return {
    genre: genreFrom(first(query.genre)),
    figureClass: figureClassFrom(first(query.cls)),
    maker: first(query.maker)?.trim().slice(0, 50) || undefined,
    shop: first(query.shop)?.trim().slice(0, 50) || undefined,
    minPrice,
    maxPrice,
  };
}

/** 링크에 실을 쿼리. 걸지 않은 조건은 빠진다. */
export function filterQuery(filters: ProductFilters): Record<string, string | undefined> {
  return {
    genre: filters.genre?.toLowerCase(),
    cls: filters.figureClass?.toLowerCase(),
    maker: filters.maker,
    shop: filters.shop,
    min: filters.minPrice?.toString(),
    max: filters.maxPrice?.toString(),
  };
}

export function hasFilters(filters: ProductFilters): boolean {
  return Object.values(filterQuery(filters)).some((v) => v !== undefined);
}
