import Link from "next/link";
import { Suspense } from "react";
import CollectCard from "@/components/CollectCard";
import { NendoroidGrid, NendoroidSearch } from "@/components/NendoroidViews";
import Pagination from "@/components/Pagination";
import { Chip, ChipList, Main, Notice, PageHead, PageTitle, Section, Skeleton, SortLink, SortList, Toolbar } from "@/components/ui";
import { fetchFigures } from "@/lib/api";
import { first, formatCount, formatPrice, hrefWith, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { figureRecordItem } from "@/lib/record-items";
import { SORTS, sortFrom, type FigureItem } from "@/lib/types";

/** 카드의 작은 글씨: 작품 · 최저가 · 파는 곳 수 */
function note(figure: FigureItem): string {
  return [
    figure.work?.title,
    figure.minPrice !== null ? formatPrice(figure.minPrice) + (figure.offerCount > 1 ? "부터" : "") : null,
    figure.shopCount > 1 ? `${figure.shopCount}곳` : null,
  ]
    .filter(Boolean)
    .join(" · ");
}

async function FigureList({ searchParams }: Pick<PageProps<"/figures">, "searchParams">) {
  const query = await searchParams;
  const q = first(query.q)?.trim() ?? "";
  const sort = sortFrom(first(query.sort));
  // 넨도로이드는 넨도 도감에 따로 있어서 피규어 묶음에 들어 있지 않다.
  const doll = first(query.kind) === "doll";
  const result = await fetchFigures({
    kind: doll ? "NENDOROID_DOLL" : "FIGURE",
    q: q || undefined,
    sort,
    page: pageFrom(first(query.page)),
    size: 48,
  });
  const current = { kind: doll ? "doll" : undefined, q: q || undefined, sort: sort === "latest" ? undefined : sort };
  const what = doll ? "넨도로이드 돌" : "피규어";

  return (
    <>
      <ChipList aria-label="종류" style={{ margin: "0 0 16px" }}>
        <li>
          <Chip href="/figures" $active={!doll} aria-current={!doll ? "true" : undefined}>
            피규어
          </Chip>
        </li>
        <li>
          <Chip href="/figures?kind=doll" $active={doll} aria-current={doll ? "true" : undefined}>
            넨도로이드 돌
          </Chip>
        </li>
      </ChipList>
      <NendoroidSearch
        q={q}
        action="/figures"
        placeholder={doll ? "캐릭터, 의상 세트, 부품" : "캐릭터, 작품명, 제조사"}
        label={`${what} 검색어`}
        hidden={doll ? { kind: "doll" } : undefined}
      />
      {result.totalItems === 0 ? (
        <Notice style={{ marginTop: 24 }}>
          {q ? (
            <>
              <strong>“{q}”에 맞는 {what}이 없습니다</strong>
              넨도로이드를 찾는다면 <Link href={hrefWith("/nendoroids", {}, { q })}>넨도 도감</Link>에서 찾아보세요.
            </>
          ) : (
            <>
              <strong>아직 {what} 정보가 없습니다</strong>
            </>
          )}
        </Notice>
      ) : (
        <>
          <Toolbar>
            <p>
              {what} {formatCount(result.totalItems)}종
            </p>
            <SortList aria-label="정렬">
              {SORTS.map((s) => (
                <li key={s.value}>
                  <SortLink
                    href={hrefWith("/figures", current, { sort: s.value === "latest" ? undefined : s.value, page: undefined })}
                    $active={s.value === sort}
                    aria-current={s.value === sort ? "true" : undefined}
                  >
                    {s.label}
                  </SortLink>
                </li>
              ))}
            </SortList>
          </Toolbar>
          <NendoroidGrid>
            {result.items.map((figure) => (
              <CollectCard
                key={figure.id}
                item={figureRecordItem({
                  id: figure.id,
                  name: figure.name,
                  imageUrl: figure.imageUrl,
                  series: figure.work?.title ?? null,
                })}
                note={note(figure)}
              />
            ))}
          </NendoroidGrid>
          <Pagination
            page={result.page}
            totalPages={result.totalPages}
            hrefs={pageHrefs(result.page, result.totalPages, (p) =>
              hrefWith("/figures", current, { page: p === 1 ? undefined : p }),
            )}
          />
        </>
      )}
    </>
  );
}

export default function FiguresPage({ searchParams }: PageProps<"/figures">) {
  return (
    <Main>
      <title>피규어 도감 | 서브월드</title>
      <PageHead>
        <PageTitle>피규어 도감</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <FigureList searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
