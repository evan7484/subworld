import type { Metadata } from "next";
import { Suspense } from "react";
import Pagination from "@/components/Pagination";
import WorkCard from "@/components/WorkCard";
import { Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton, WorkGrid } from "@/components/ui";
import { fetchWorks } from "@/lib/api";
import { first, formatCount, hrefWith, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";

export const metadata: Metadata = { title: "작품별" };

async function WorkList({ searchParams }: Pick<PageProps<"/works">, "searchParams">) {
  const page = pageFrom(first((await searchParams).page));
  const works = await fetchWorks({ page, size: 36 });

  if (works.totalItems === 0) return <Notice>아직 수집된 작품이 없습니다.</Notice>;

  return (
    <>
      <PageMeta style={{ marginBottom: 24 }}>작품 {formatCount(works.totalItems)}개, 상품이 많은 순</PageMeta>
      <WorkGrid>
        {works.items.map((work) => (
          <WorkCard key={work.id} work={work} />
        ))}
      </WorkGrid>
      <Pagination
        page={works.page}
        totalPages={works.totalPages}
        hrefs={pageHrefs(works.page, works.totalPages, (p) => hrefWith("/works", {}, { page: p === 1 ? undefined : p }))}
      />
    </>
  );
}

export default function WorksPage({ searchParams }: PageProps<"/works">) {
  return (
    <Main>
      <PageHead>
        <PageTitle>작품별</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 16 }}>
        <Suspense fallback={<Skeleton />}>
          <WorkList searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
