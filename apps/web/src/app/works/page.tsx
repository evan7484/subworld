import type { Metadata } from "next";
import { Suspense } from "react";
import Pagination from "@/components/Pagination";
import WorkCard from "@/components/WorkCard";
import { Chip, ChipList, Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton, WorkGrid } from "@/components/ui";
import { fetchWorks } from "@/lib/api";
import { first, formatCount, hrefWith, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { GENRE_LABEL, genreFrom, WORK_GENRES } from "@/lib/types";

export const metadata: Metadata = {
  title: "작품별",
  description: "애니메이션과 게임 작품별로 피규어, 굿즈, 음반을 모아 봅니다.",
  alternates: { canonical: "/works" },
};

async function WorkList({ searchParams }: Pick<PageProps<"/works">, "searchParams">) {
  const query = await searchParams;
  const page = pageFrom(first(query.page));
  const genre = genreFrom(first(query.genre));
  const works = await fetchWorks({ genre, page, size: 36 });
  const current = { genre: genre?.toLowerCase() };

  const chips = (
    <ChipList aria-label="장르" style={{ margin: "0 0 20px" }}>
      <li>
        <Chip href="/works" $active={!genre} aria-current={!genre ? "true" : undefined}>
          전체
        </Chip>
      </li>
      {WORK_GENRES.map((g) => (
        <li key={g}>
          <Chip href={`/works?genre=${g.toLowerCase()}`} $active={g === genre} aria-current={g === genre ? "true" : undefined}>
            {GENRE_LABEL[g]}
          </Chip>
        </li>
      ))}
    </ChipList>
  );

  if (works.totalItems === 0) {
    return (
      <>
        {chips}
        <Notice>{genre ? `${GENRE_LABEL[genre]} 작품이 아직 없습니다.` : "아직 수집된 작품이 없습니다."}</Notice>
      </>
    );
  }

  return (
    <>
      {chips}
      <PageMeta style={{ marginBottom: 24 }}>
        {genre ? `${GENRE_LABEL[genre]} ` : ""}작품 {formatCount(works.totalItems)}개
      </PageMeta>
      <WorkGrid data-results>
        {works.items.map((work) => (
          <WorkCard key={work.id} work={work} />
        ))}
      </WorkGrid>
      <Pagination
        page={works.page}
        totalPages={works.totalPages}
        hrefs={pageHrefs(works.page, works.totalPages, (p) => hrefWith("/works", current, { page: p === 1 ? undefined : p }))}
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
