import { Suspense } from "react";
import NendoroidCard from "@/components/NendoroidCard";
import { NendoroidGrid, NendoroidSearch } from "@/components/NendoroidViews";
import Pagination from "@/components/Pagination";
import { Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton, SortLink, SortList, Toolbar } from "@/components/ui";
import { fetchNendoroids } from "@/lib/api";
import { first, formatCount, hrefWith, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";

const SORTS = [
  { value: "number_desc", label: "새 번호순" },
  { value: "number_asc", label: "1번부터" },
] as const;

async function NendoroidList({ searchParams }: Pick<PageProps<"/nendoroids">, "searchParams">) {
  const query = await searchParams;
  const q = first(query.q)?.trim() ?? "";
  const sort = SORTS.find((s) => s.value === first(query.sort))?.value ?? "number_desc";
  const result = await fetchNendoroids({ q, sort, page: pageFrom(first(query.page)), size: 48 });
  const current = { q: q || undefined, sort: sort === "number_desc" ? undefined : sort };

  return (
    <>
      <NendoroidSearch q={q} />
      {result.totalItems === 0 ? (
        <Notice style={{ marginTop: 24 }}>
          {q ? (
            <>
              <strong>“{q}”에 맞는 넨도로이드가 없습니다</strong>
              번호만 넣거나 캐릭터 이름의 일부로 다시 찾아보세요.
            </>
          ) : (
            <>
              <strong>아직 넨도로이드 정보가 없습니다</strong>
              API 서버에서 넨도로이드 수집을 한 번 실행하면 채워집니다.
            </>
          )}
        </Notice>
      ) : (
        <>
          <Toolbar>
            <p>넨도로이드 {formatCount(result.totalItems)}종</p>
            <SortList aria-label="정렬">
              {SORTS.map((s) => (
                <li key={s.value}>
                  <SortLink
                    href={hrefWith("/nendoroids", current, { sort: s.value === "number_desc" ? undefined : s.value, page: undefined })}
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
            {result.items.map((n) => (
              <NendoroidCard key={n.number} nendoroid={n} />
            ))}
          </NendoroidGrid>
          <Pagination
            page={result.page}
            totalPages={result.totalPages}
            hrefs={pageHrefs(result.page, result.totalPages, (p) =>
              hrefWith("/nendoroids", current, { page: p === 1 ? undefined : p }),
            )}
          />
        </>
      )}
    </>
  );
}

export default function NendoroidsPage({ searchParams }: PageProps<"/nendoroids">) {
  return (
    <Main>
      <title>넨도로이드 도감 | 서브월드</title>
      <PageHead>
        <PageTitle>넨도로이드 도감</PageTitle>
        <PageMeta>번호별 넨도로이드 정보와 국내 판매처를 모았습니다. 보유·찜·예약은 로그인 없이 바로 기록할 수 있습니다.</PageMeta>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <NendoroidList searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
