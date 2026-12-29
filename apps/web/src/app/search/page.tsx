import { Suspense } from "react";
import ProductListing from "@/components/ProductListing";
import { WorkRow, WorkRowList } from "@/components/WorkCard";
import { Main, Notice, PageHead, PageTitle, Section, SectionHead, SectionTitle, Skeleton } from "@/components/ui";
import { fetchWorks } from "@/lib/api";
import { productFiltersFrom } from "@/lib/filters";
import { first, pageFrom } from "@/lib/format";
import { sortFrom, nendoFilterFrom } from "@/lib/types";

async function SearchContent({ searchParams }: Pick<PageProps<"/search">, "searchParams">) {
  const query = await searchParams;
  const q = first(query.q)?.trim() ?? "";

  if (!q) {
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

  const works = await fetchWorks({ q, size: 6 });

  return (
    <>
      <title>{`"${q}" 검색 결과 | 서브월드`}</title>
      <PageHead>
        <PageTitle>“{q}” 검색 결과</PageTitle>
      </PageHead>
      {works.items.length > 0 && (
        <Section style={{ marginTop: 32 }}>
          <SectionHead>
            <SectionTitle>작품</SectionTitle>
          </SectionHead>
          <WorkRowList>
            {works.items.map((work) => (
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
          sort={sortFrom(first(query.sort))}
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
