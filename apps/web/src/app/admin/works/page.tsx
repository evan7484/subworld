import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { GenreEditList, NendoroidSearch } from "@/components/NendoroidViews";
import Pagination from "@/components/Pagination";
import { Chip, ChipList, Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { getAdminViewer } from "@/lib/admin";
import { fetchWorks } from "@/lib/api";
import { first, formatCount, hrefWith, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { editGenreAction } from "./actions";

export const metadata: Metadata = {
  title: "작품 장르 보정",
  robots: { index: false },
};

async function AdminContent({ searchParams }: Pick<PageProps<"/admin/works">, "searchParams">) {
  const query = await searchParams;
  // 관리자가 아니면 화면이 있다는 것도 알리지 않는다.
  if (!(await getAdminViewer())) notFound();

  const q = first(query.q)?.trim() ?? "";
  const page = pageFrom(first(query.page));
  // fill=missing: 장르가 없는 작품을 채우는 화면. 없으면 추정한 장르를 확인하는 화면.
  const missing = first(query.fill) === "missing";
  // 검색어가 있으면 이미 정한 것도 고칠 수 있게 전부 보여준다.
  const result = await fetchWorks({
    q,
    missingGenre: missing && q === "",
    guessedGenre: !missing && q === "",
    page,
    size: 30,
  });
  const current = { fill: missing ? "missing" : undefined, q: q || undefined };
  const back = hrefWith("", current, { page: page === 1 ? undefined : page });
  const saved = first(query.saved);
  const failed = first(query.failed);

  return (
    <>
      <ChipList aria-label="볼 작품" style={{ margin: "0 0 16px" }}>
        <li>
          <Chip href="/admin/works" $active={!missing} aria-current={!missing ? "true" : undefined}>
            추정 장르 검토
          </Chip>
        </li>
        <li>
          <Chip href="/admin/works?fill=missing" $active={missing} aria-current={missing ? "true" : undefined}>
            장르 없음
          </Chip>
        </li>
      </ChipList>
      <NendoroidSearch
        q={q}
        action="/admin/works"
        placeholder="작품명"
        label="작품 검색어"
        hidden={current.fill ? { fill: current.fill } : undefined}
      />
      <PageMeta style={{ margin: "16px 0" }} role="status">
        {saved && "저장했습니다. "}
        {failed && "저장하지 못했습니다. "}
        {q
          ? `“${q}” ${formatCount(result.totalItems)}개`
          : missing
            ? `장르가 없는 작품 ${formatCount(result.totalItems)}개`
            : `장르를 추정으로 채운 작품 ${formatCount(result.totalItems)}개`}
      </PageMeta>
      {result.totalItems === 0 ? (
        <Notice>{q ? "맞는 작품이 없습니다." : missing ? "장르가 빠진 작품이 없습니다." : "검토할 추정 장르가 없습니다."}</Notice>
      ) : (
        <>
          <GenreEditList items={result.items} back={back} save={editGenreAction} />
          <Pagination
            page={result.page}
            totalPages={result.totalPages}
            hrefs={pageHrefs(result.page, result.totalPages, (p) =>
              hrefWith("/admin/works", current, { page: p === 1 ? undefined : p }),
            )}
          />
        </>
      )}
    </>
  );
}

export default function AdminWorksPage({ searchParams }: PageProps<"/admin/works">) {
  return (
    <Main>
      <PageHead>
        <PageTitle>작품 장르 보정</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <AdminContent searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
