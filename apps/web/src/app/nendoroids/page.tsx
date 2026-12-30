import type { Metadata } from "next";
import { Suspense } from "react";
import CatalogTabs from "@/components/CatalogTabs";
import CollectCard from "@/components/CollectCard";
import { NendoroidGrid, NendoroidSearch } from "@/components/NendoroidViews";
import Pagination from "@/components/Pagination";
import { Chip, ChipList, Main, Notice, PageHead, PageTitle, Section, Skeleton, SortLink, SortList, Toolbar } from "@/components/ui";
import { fetchNendoroids } from "@/lib/api";
import { first, formatCount, hrefWith, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { nendoroidRecordItem } from "@/lib/record-items";
import { GENDER_LABEL, genderFrom, NENDOROID_GENDERS } from "@/lib/types";

export const metadata: Metadata = {
  title: "넨도로이드 도감·최저가 비교",
  description: "넨도로이드를 번호와 작품으로 찾고, 국내 판매처의 최저가를 비교하고, 내 컬렉션을 기록하세요.",
  alternates: { canonical: "/nendoroids" },
};

const SORTS = [
  { value: "number_desc", label: "새 번호순" },
  { value: "number_asc", label: "1번부터" },
] as const;

async function NendoroidList({ searchParams }: Pick<PageProps<"/nendoroids">, "searchParams">) {
  const query = await searchParams;
  const q = first(query.q)?.trim() ?? "";
  const sort = SORTS.find((s) => s.value === first(query.sort))?.value ?? "number_desc";
  const gender = genderFrom(first(query.gender));
  const result = await fetchNendoroids({ q, gender, sort, page: pageFrom(first(query.page)), size: 48 });
  const current = {
    q: q || undefined,
    gender: gender?.toLowerCase(),
    sort: sort === "number_desc" ? undefined : sort,
  };

  return (
    <>
      <NendoroidSearch q={q} hidden={gender ? { gender: gender.toLowerCase() } : undefined} />
      <ChipList aria-label="성별로 거르기">
        <li>
          <Chip
            href={hrefWith("/nendoroids", current, { gender: undefined, page: undefined })}
            $active={!gender}
            aria-current={!gender ? "true" : undefined}
          >
            전체
          </Chip>
        </li>
        {NENDOROID_GENDERS.map((g) => (
          <li key={g}>
            <Chip
              href={hrefWith("/nendoroids", current, { gender: g.toLowerCase(), page: undefined })}
              $active={g === gender}
              aria-current={g === gender ? "true" : undefined}
            >
              {GENDER_LABEL[g]}
            </Chip>
          </li>
        ))}
      </ChipList>
      {result.totalItems === 0 ? (
        <Notice style={{ marginTop: 24 }}>
          {gender ? (
            <>
              <strong>조건에 맞는 넨도로이드가 없습니다</strong>
            </>
          ) : q ? (
            <>
              <strong>“{q}”에 맞는 넨도로이드가 없습니다</strong>
            </>
          ) : (
            <>
              <strong>아직 넨도로이드 정보가 없습니다</strong>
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
          <NendoroidGrid data-results>
            {result.items.map((n) => (
              <CollectCard key={n.number} item={nendoroidRecordItem(n)} />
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
      <PageHead>
        <PageTitle>넨도 도감</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <CatalogTabs active="nendoroid" />
        <Suspense fallback={<Skeleton $height={480} />}>
          <NendoroidList searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
