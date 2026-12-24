import { Suspense } from "react";
import ProductListing from "@/components/ProductListing";
import { Main, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { first, pageFrom } from "@/lib/format";
import { sortFrom } from "@/lib/types";

async function DealsContent({ searchParams }: Pick<PageProps<"/deals">, "searchParams">) {
  const query = await searchParams;
  return (
    <ProductListing
      basePath="/deals"
      query={{}}
      filter={{ dropped: true }}
      sort={sortFrom(first(query.sort))}
      page={pageFrom(first(query.page))}
      empty={
        <>
          <strong>최근 30일 동안 가격이 내린 상품이 없습니다</strong>
          가격은 매일 새벽 수집할 때 비교합니다. 기록이 쌓이면 여기에 나타납니다.
        </>
      }
    />
  );
}

export default function DealsPage({ searchParams }: PageProps<"/deals">) {
  return (
    <Main>
      <title>가격 내린 상품 | 서브월드</title>
      <PageHead>
        <PageTitle>가격 내린 상품</PageTitle>
        <PageMeta>최근 30일 사이 지난 수집 때보다 가격이 내려간 상품입니다.</PageMeta>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <DealsContent searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
