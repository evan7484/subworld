import Pagination from "@/components/Pagination";
import ProductCard from "@/components/ProductCard";
import { Notice, ProductGrid, SortLink, SortList, Toolbar } from "@/components/ui";
import { fetchProducts } from "@/lib/api";
import { formatCount, hrefWith } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { SORTS, type ProductType, type SortValue } from "@/lib/types";

/**
 * 정렬·쪽 이동이 붙은 상품 목록. 작품·종류·검색 화면이 함께 쓴다.
 *
 * @param basePath 정렬·쪽 링크의 기준 경로
 * @param query 링크에 유지할 현재 쿼리 (sort, page는 이 컴포넌트가 덮어쓴다)
 */
export default async function ProductListing({
  basePath,
  query,
  filter,
  sort,
  page,
  showWork = true,
  empty,
}: {
  basePath: string;
  query: Record<string, string | undefined>;
  filter: { workId?: number; type?: ProductType; q?: string; releaseMonth?: string; dropped?: boolean };
  sort: SortValue;
  page: number;
  showWork?: boolean;
  empty: React.ReactNode;
}) {
  // 가격 내린 상품 목록에서는 기본 정렬이 "최근에 내린 순"이다.
  const result = await fetchProducts({
    ...filter,
    sort: filter.dropped && sort === "latest" ? "price_changed" : sort,
    page,
    size: 24,
  });

  if (result.totalItems === 0) return <Notice style={{ marginTop: 24 }}>{empty}</Notice>;

  const sortQuery = (value: SortValue) => (value === "latest" ? undefined : value);

  return (
    <>
      <Toolbar>
        <p>상품 {formatCount(result.totalItems)}개</p>
        <SortList aria-label="정렬">
          {SORTS.map((s) => (
            <li key={s.value}>
              <SortLink
                href={hrefWith(basePath, query, { sort: sortQuery(s.value), page: undefined })}
                $active={s.value === sort}
                aria-current={s.value === sort ? "true" : undefined}
              >
                {filter.dropped && s.value === "latest" ? "최근에 내린 순" : s.label}
              </SortLink>
            </li>
          ))}
        </SortList>
      </Toolbar>
      <ProductGrid>
        {result.items.map((product) => (
          <ProductCard key={product.id} product={product} showWork={showWork} />
        ))}
      </ProductGrid>
      <Pagination
        page={result.page}
        totalPages={result.totalPages}
        hrefs={pageHrefs(result.page, result.totalPages, (p) =>
          hrefWith(basePath, query, { sort: sortQuery(sort), page: p === 1 ? undefined : p }),
        )}
      />
    </>
  );
}
