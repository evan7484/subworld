import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import ProductListing from "@/components/ProductListing";
import TypeTabs from "@/components/TypeTabs";
import { Main, PageHead, PageTitle, Section, Skeleton } from "@/components/ui";
import { fetchTypes } from "@/lib/api";
import { productFiltersFrom } from "@/lib/filters";
import { first, pageFrom } from "@/lib/format";
import { nendoFilterFrom, PRODUCT_TYPES, productSortFrom, TYPE_LABEL, typeFromSlug, typeSlug, type ProductType } from "@/lib/types";

export async function generateMetadata({ params }: PageProps<"/types/[type]">): Promise<Metadata> {
  const type = typeFromSlug((await params).type);
  if (!type) return {};
  return {
    title: `애니 ${TYPE_LABEL[type]} 모음`,
    description: `여러 쇼핑몰의 애니 ${TYPE_LABEL[type]} 상품을 한곳에 모았습니다. 작품, 제조사, 가격으로 골라 봅니다.`,
    alternates: { canonical: `/types/${typeSlug(type)}` },
  };
}

const TYPE_HREFS = Object.fromEntries(PRODUCT_TYPES.map((t) => [t, `/types/${typeSlug(t)}`])) as Record<
  ProductType,
  string
>;

async function TypeContent({ params, searchParams }: PageProps<"/types/[type]">) {
  const type = typeFromSlug((await params).type);
  if (!type) notFound();
  const [types, query] = await Promise.all([fetchTypes(), searchParams]);

  return (
    <>
      <PageHead>
        <PageTitle>{TYPE_LABEL[type]}</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <TypeTabs types={types} active={type} hrefs={TYPE_HREFS} />
        <ProductListing
          basePath={`/types/${typeSlug(type)}`}
          query={{}}
          filter={{ type }}
          sort={productSortFrom(first(query.sort))}
          page={pageFrom(first(query.page))}
          nendo={type === "FIGURE" ? nendoFilterFrom(first(query.nendo)) : undefined}
          filters={productFiltersFrom(query)}
          empty={`${TYPE_LABEL[type]} 상품이 아직 없습니다.`}
        />
      </Section>
    </>
  );
}

export default function TypePage(props: PageProps<"/types/[type]">) {
  return (
    <Main>
      <Suspense fallback={<Skeleton $height={480} style={{ marginTop: 48 }} />}>
        <TypeContent {...props} />
      </Suspense>
    </Main>
  );
}
