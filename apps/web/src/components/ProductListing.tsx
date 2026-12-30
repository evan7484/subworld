import Pagination from "@/components/Pagination";
import ProductCard from "@/components/ProductCard";
import { Chip, ChipList, Notice, ProductGrid, SortLink, SortList, Toolbar } from "@/components/ui";
import ProductFilters from "@/components/ProductFilters";
import { fetchFacets, fetchProducts } from "@/lib/api";
import { filterQuery, hasFilters, type ProductFilters as Filters } from "@/lib/filters";
import { formatCount, hrefWith } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { NENDO_FILTERS, PRODUCT_SORTS, RELEVANCE, type NendoFilter, type ProductSort, type ProductType } from "@/lib/types";

/**
 * 정렬·쪽 이동이 붙은 상품 목록. 작품·종류·검색 화면이 함께 쓴다.
 *
 * @param basePath 정렬·쪽 링크의 기준 경로
 * @param query 링크에 유지할 현재 쿼리 (sort, page, nendo와 필터 조건은 이 컴포넌트가 덮어쓴다)
 * @param filters 장르·분류·제조사·쇼핑몰·가격 조건. 넘기면 조건을 고르는 칸이 목록 위에 붙는다
 * @param relevance 검색 화면. 정렬에 "관련순"이 생기고 그것이 기본이 된다
 * @param nendo 넨도로이드 필터. 넘기면 "전체 / 넨도로이드만 / 넨도로이드 제외" 선택이 목록 위에 붙는다
 */
export default async function ProductListing({
  basePath,
  query,
  filter,
  sort,
  page,
  showWork = true,
  relevance = false,
  nendo,
  filters,
  empty,
}: {
  basePath: string;
  query: Record<string, string | undefined>;
  filter: { workId?: number; type?: ProductType; q?: string; releaseMonth?: string; dropped?: boolean; gacha?: boolean };
  sort: ProductSort | "relevance";
  page: number;
  showWork?: boolean;
  relevance?: boolean;
  nendo?: NendoFilter;
  filters?: Filters;
  empty: React.ReactNode;
}) {
  // 가격 내린 상품 목록에서는 기본 정렬이 "최근에 내린 순"이다.
  const sorts = relevance ? [RELEVANCE, ...PRODUCT_SORTS] : PRODUCT_SORTS;
  const sortQuery = (value: string) => (value === sorts[0].value ? undefined : value);
  const nendoQuery = nendo && nendo !== "all" ? nendo : undefined;
  const active = filters ?? {};
  const filtered = hasFilters(active);
  // 넨도로이드 선택과 조건은 서로를 유지한다.
  const baseQuery = { ...query, ...filterQuery(active) };
  const linkQuery = { ...baseQuery, nendo: nendoQuery };
  const figureScope = !filter.type || filter.type === "FIGURE";
  const [result, facets] = await Promise.all([
    fetchProducts({
    ...filter,
    genre: active.genre,
    figureClass: figureScope ? active.figureClass : undefined,
    maker: active.maker,
    source: active.shop,
    minPrice: active.minPrice,
    maxPrice: active.maxPrice,
    nendoroid: nendo === "only" ? true : nendo === "exclude" ? false : undefined,
    sort: filter.dropped && sort === "latest" ? "price_changed" : sort,
    page,
    size: 24,
    }),
    filters ? fetchFacets({ workId: filter.workId, type: filter.type }) : undefined,
  ]);

  const panel = filters && facets && (
    <ProductFilters
      action={basePath}
      keep={{ ...query, nendo: nendoQuery, sort: sortQuery(sort) }}
      clearHref={hrefWith(basePath, query, { nendo: nendoQuery, sort: sortQuery(sort) })}
      filters={active}
      makers={facets.makers}
      shops={facets.sources}
      show={{ genre: filter.workId === undefined, figureClass: figureScope }}
    />
  );

  const nendoChips = nendo && (
    <ChipList aria-label="넨도로이드 필터">
      {NENDO_FILTERS.map((f) => (
        <li key={f.value}>
          <Chip
            href={hrefWith(basePath, baseQuery, { nendo: f.value === "all" ? undefined : f.value })}
            $active={f.value === nendo}
            aria-current={f.value === nendo ? "true" : undefined}
          >
            {f.label}
          </Chip>
        </li>
      ))}
    </ChipList>
  );
  const chips = (
    <>
      {nendoChips}
      {panel}
    </>
  );

  if (result.totalItems === 0) {
    return (
      <>
        {chips}
        <Notice style={{ marginTop: 24 }}>
          {filtered ? (
            <>
              <strong>조건에 맞는 상품이 없습니다</strong>
            </>
          ) : nendoQuery ? (
            nendo === "only" ? (
              "넨도로이드 상품이 없습니다."
            ) : (
              "넨도로이드를 뺀 상품이 없습니다."
            )
          ) : (
            empty
          )}
        </Notice>
      </>
    );
  }

  return (
    <>
      {chips}
      <Toolbar>
        <p>상품 {formatCount(result.totalItems)}개</p>
        <SortList aria-label="정렬">
          {sorts.map((s) => (
            <li key={s.value}>
              <SortLink
                href={hrefWith(basePath, linkQuery, { sort: sortQuery(s.value), page: undefined })}
                $active={s.value === sort}
                aria-current={s.value === sort ? "true" : undefined}
              >
                {filter.dropped && s.value === "latest" ? "최근에 내린 순" : s.label}
              </SortLink>
            </li>
          ))}
        </SortList>
      </Toolbar>
      <ProductGrid data-results>
        {result.items.map((product) => (
          <ProductCard key={product.id} product={product} showWork={showWork} />
        ))}
      </ProductGrid>
      <Pagination
        page={result.page}
        totalPages={result.totalPages}
        hrefs={pageHrefs(result.page, result.totalPages, (p) =>
          hrefWith(basePath, linkQuery, { sort: sortQuery(sort), page: p === 1 ? undefined : p }),
        )}
      />
    </>
  );
}
