import type { Metadata } from "next";
import { Suspense } from "react";
import ProductListing from "@/components/ProductListing";
import { Main, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { first, pageFrom } from "@/lib/format";
import { productSortFrom } from "@/lib/types";

export const metadata: Metadata = {
  title: "가격 내린 피규어·애니 굿즈",
  description: "최근 30일 안에 값이 내린 피규어와 애니 굿즈를 쇼핑몰별로 모았습니다.",
  alternates: { canonical: "/deals" },
};

async function DealsContent({ searchParams }: Pick<PageProps<"/deals">, "searchParams">) {
  const query = await searchParams;
  return (
    <ProductListing
      basePath="/deals"
      query={{}}
      filter={{ dropped: true }}
      sort={productSortFrom(first(query.sort))}
      page={pageFrom(first(query.page))}
      empty={
        <>
          <strong>최근 30일 동안 가격이 내린 상품이 없습니다</strong>
        </>
      }
    />
  );
}

export default function DealsPage({ searchParams }: PageProps<"/deals">) {
  return (
    <Main>
      <PageHead>
        <PageTitle>가격 내린 상품</PageTitle>
        <PageMeta>최근 30일</PageMeta>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <DealsContent searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
