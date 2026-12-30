import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { GenderEditList, KoreanEditList, NendoroidSearch } from "@/components/NendoroidViews";
import Pagination from "@/components/Pagination";
import { Chip, ChipList, Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { getAdminViewer } from "@/lib/admin";
import { fetchNendoroids } from "@/lib/api";
import { first, formatCount, hrefWith, nendoroidNumberLabel, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { editGenderAction, editKoreanAction, editKoreanPageAction } from "./actions";

export const metadata: Metadata = {
  title: "넨도로이드 정보 보정",
  robots: { index: false },
};

/** 첫 번째가 기본 화면이다. filter는 검색어가 없을 때만 건다. */
const TABS = [
  { fill: undefined, label: "번역 검토", gender: false, filter: { guessedKo: true } },
  { fill: "ko", label: "한글 이름 없음", gender: false, filter: { missingKo: true } },
  { fill: "all", label: "전체 이름", gender: false, filter: {} },
  { fill: "review", label: "추정 성별 검토", gender: true, filter: { guessedGender: true } },
  { fill: "gender", label: "성별 없음", gender: true, filter: { missingGender: true } },
];

async function AdminContent({ searchParams }: Pick<PageProps<"/admin/nendoroids">, "searchParams">) {
  const query = await searchParams;
  // 관리자가 아니면 화면이 있다는 것도 알리지 않는다.
  if (!(await getAdminViewer())) notFound();

  const q = first(query.q)?.trim() ?? "";
  const page = pageFrom(first(query.page));
  const tab = TABS.find((t) => t.fill === first(query.fill)) ?? TABS[0];
  // 검색어가 있으면 이미 적은 것도 고칠 수 있게 전부 보여준다.
  const result = await fetchNendoroids({ q, ...(q === "" ? tab.filter : {}), sort: "number_desc", page, size: 30 });
  const current = { fill: tab.fill, q: q || undefined };
  const back = hrefWith("", current, { page: page === 1 ? undefined : page });
  const saved = first(query.saved);
  const savedCount = first(query.savedCount);
  const failed = first(query.failed);

  return (
    <>
      <ChipList aria-label="고칠 항목" style={{ margin: "0 0 16px" }}>
        {TABS.map((t) => (
          <li key={t.label}>
            <Chip
              href={hrefWith("/admin/nendoroids", {}, { fill: t.fill })}
              $active={t === tab}
              aria-current={t === tab ? "true" : undefined}
            >
              {t.label}
            </Chip>
          </li>
        ))}
      </ChipList>
      <NendoroidSearch q={q} action="/admin/nendoroids" hidden={tab.fill ? { fill: tab.fill } : undefined} />
      <PageMeta style={{ margin: "16px 0" }} role="status">
        {saved && `${nendoroidNumberLabel(saved)} 저장했습니다. `}
        {savedCount && `${savedCount}종 저장했습니다. `}
        {failed && `${nendoroidNumberLabel(failed)} 저장하지 못했습니다. `}
        {q && `“${q}” `}
        {formatCount(result.totalItems)}종
      </PageMeta>
      {result.totalItems === 0 ? (
        <Notice>해당하는 넨도로이드가 없습니다.</Notice>
      ) : (
        <>
          {tab.gender ? (
            <GenderEditList items={result.items} back={back} save={editGenderAction} />
          ) : (
            <KoreanEditList
              // 저장하고 돌아오면 칸을 새 값으로 다시 그린다.
              key={`${back}:${saved ?? ""}:${savedCount ?? ""}`}
              items={result.items}
              back={back}
              save={editKoreanAction}
              saveAll={editKoreanPageAction}
            />
          )}
          <Pagination
            page={result.page}
            totalPages={result.totalPages}
            hrefs={pageHrefs(result.page, result.totalPages, (p) =>
              hrefWith("/admin/nendoroids", current, { page: p === 1 ? undefined : p }),
            )}
          />
        </>
      )}
    </>
  );
}

export default function AdminNendoroidsPage({ searchParams }: PageProps<"/admin/nendoroids">) {
  return (
    <Main>
      <PageHead>
        <PageTitle>넨도로이드 정보 보정</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <AdminContent searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
