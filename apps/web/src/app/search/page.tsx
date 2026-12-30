import type { Metadata } from "next";
import { Suspense } from "react";
import ProductListing from "@/components/ProductListing";
import { WorkRow, WorkRowList } from "@/components/WorkCard";
import { Chip, ChipRow, Main, Notice, PageHead, PageMeta, PageTitle, Section, SectionHead, SectionTitle, Skeleton } from "@/components/ui";
import { fetchRelated } from "@/lib/api";
import { productFiltersFrom } from "@/lib/filters";
import { first, hrefWith, pageFrom } from "@/lib/format";
import { nendoFilterFrom, RELEVANCE, productSortFrom } from "@/lib/types";

export async function generateMetadata({ searchParams }: PageProps<"/search">): Promise<Metadata> {
  const q = first((await searchParams).q)?.trim();
  return { title: q ? `“${q}” 검색 결과` : "검색", robots: { index: false } };
}

async function SearchContent({ searchParams }: Pick<PageProps<"/search">, "searchParams">) {
  const query = await searchParams;
  const typed = first(query.q)?.trim() ?? "";

  if (!typed) {
    return (
      <>
        <PageHead>
          <PageTitle>검색</PageTitle>
        </PageHead>
        <Section style={{ marginTop: 24 }}>
          <Notice>위 검색창에 작품명이나 상품명을 입력하세요.</Notice>
        </Section>
      </>
    );
  }

  const { corrected, works, terms } = await fetchRelated(typed);
  // 적은 대로는 결과가 없으면 고친 말로 찾아 보여준다.
  const q = corrected ?? typed;
  const sort = first(query.sort);

  return (
    <>
      <PageHead>
        <PageTitle>“{q}” 검색 결과</PageTitle>
        {corrected && <PageMeta>“{typed}”에 맞는 상품이 없어 “{corrected}”로 찾았습니다.</PageMeta>}
      </PageHead>
      {terms.length > 0 && (
        <ChipRow aria-label="관련 검색어">
          {terms.map((term) => (
            <li key={term}>
              <Chip href={hrefWith("/search", {}, { q: term })} $active={false}>
                {term}
              </Chip>
            </li>
          ))}
        </ChipRow>
      )}
      {works.length > 0 && (
        <Section style={{ marginTop: 32 }}>
          <SectionHead>
            <SectionTitle>작품</SectionTitle>
          </SectionHead>
          <WorkRowList>
            {works.map((work) => (
              <WorkRow key={work.id} work={work} />
            ))}
          </WorkRowList>
        </Section>
      )}
      <Section style={{ marginTop: 48 }}>
        <SectionHead>
          <SectionTitle>상품</SectionTitle>
        </SectionHead>
        <ProductListing
          basePath="/search"
          query={{ q }}
          filter={{ q }}
          relevance
          sort={sort ? productSortFrom(sort) : RELEVANCE.value}
          page={pageFrom(first(query.page))}
          nendo={nendoFilterFrom(first(query.nendo))}
          filters={productFiltersFrom(query)}
          empty={
            <>
              <strong>“{q}”에 맞는 상품이 없습니다</strong>
            </>
          }
        />
      </Section>
    </>
  );
}

export default function SearchPage({ searchParams }: PageProps<"/search">) {
  return (
    <Main>
      <Suspense fallback={<Skeleton $height={480} style={{ marginTop: 48 }} />}>
        <SearchContent searchParams={searchParams} />
      </Suspense>
    </Main>
  );
}
